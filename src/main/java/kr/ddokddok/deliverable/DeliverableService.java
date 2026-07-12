package kr.ddokddok.deliverable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import kr.ddokddok.common.NotFoundException;
import kr.ddokddok.common.UnsupportedFileTypeException;
import kr.ddokddok.index.IndexingRequestedEvent;
import kr.ddokddok.index.IndexingService;
import kr.ddokddok.org.Team;
import kr.ddokddok.org.TeamRepository;
import kr.ddokddok.user.User;
import kr.ddokddok.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeliverableService {

    private final DeliverableRepository deliverableRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final PoiTextExtractor textExtractor;
    private final UploadProperties uploadProperties;
    private final IndexingService indexingService;
    private final ApplicationEventPublisher eventPublisher;

    public List<Deliverable> findByTeam(UUID teamId) {
        return deliverableRepository.findByTeamIdOrderByCreatedAtDesc(teamId);
    }

    public List<Deliverable> findByProject(UUID projectId) {
        return deliverableRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
    }

    public Deliverable getOrThrow(UUID deliverableId) {
        return deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new NotFoundException("산출물을 찾을 수 없습니다: " + deliverableId));
    }

    /**
     * ADMIN이거나, 사용자의 소속 부서명이 대상 팀 이름과 같아야 그 팀의 산출물을 관리(업로드/삭제/재인덱싱)할 수 있다.
     * 팀은 프로젝트마다 새로 생성되는 별개의 row이지만, 이름이 같으면(예: "사업관리팀") 관리 권한을 인정한다.
     */
    public void assertCanManageTeam(String userEmail, UUID teamId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("사용자를 찾을 수 없습니다: " + userEmail));
        if (user.getRole() == User.Role.ADMIN) {
            return;
        }
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + teamId));
        if (!team.getName().equals(user.getDepartment())) {
            throw new AccessDeniedException(
                    "\"" + team.getName() + "\" 팀의 산출물을 관리할 권한이 없습니다(소속 부서: "
                            + (user.getDepartment() == null ? "없음" : user.getDepartment()) + ").");
        }
    }

    public void assertCanManageDeliverable(String userEmail, UUID deliverableId) {
        assertCanManageTeam(userEmail, getOrThrow(deliverableId).getTeamId());
    }

    public Map<UUID, String> resolveUploaderEmails(List<Deliverable> deliverables) {
        List<UUID> uploaderIds = deliverables.stream()
                .map(Deliverable::getUploadedBy)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (uploaderIds.isEmpty()) {
            return new HashMap<>();
        }
        return new java.util.HashMap<>(userRepository.findAllById(uploaderIds).stream()
                .collect(Collectors.toMap(User::getId, User::getEmail)));
    }

    @Transactional
    public Deliverable upload(UUID teamId, MultipartFile file, UUID uploadedBy) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + teamId));

        String originalFilename = file.getOriginalFilename();
        Deliverable.FileType fileType = resolveFileType(originalFilename);

        Path storedPath = saveToDisk(team.getProjectId(), teamId, originalFilename, file);

        String extractedText = null;
        String extractionError = null;
        Deliverable.ExtractionStatus status;
        try (InputStream in = Files.newInputStream(storedPath)) {
            extractedText = textExtractor.extract(fileType, in);
            status = Deliverable.ExtractionStatus.SUCCESS;
        } catch (Exception e) {
            status = Deliverable.ExtractionStatus.FAILED;
            extractionError = e.getMessage();
        }

        Deliverable deliverable = new Deliverable(
                team.getProjectId(),
                teamId,
                originalFilename,
                fileType,
                storedPath.toString(),
                file.getSize(),
                status,
                extractionError,
                extractedText,
                uploadedBy
        );
        deliverableRepository.save(deliverable);
        eventPublisher.publishEvent(new IndexingRequestedEvent(deliverable.getId()));
        return deliverable;
    }

    @Transactional
    public void delete(UUID deliverableId) {
        Deliverable deliverable = getOrThrow(deliverableId);
        deliverableRepository.delete(deliverable);
        indexingService.deleteIndex(deliverableId);
        try {
            Files.deleteIfExists(Path.of(deliverable.getStoredPath()));
        } catch (IOException ignored) {
            // 파일 삭제 실패는 DB 정합성에 영향을 주지 않으므로 무시한다.
        }
    }

    @Transactional
    public Deliverable reindex(UUID deliverableId) {
        Deliverable deliverable = getOrThrow(deliverableId);
        deliverable.markIndexingPending();
        eventPublisher.publishEvent(new IndexingRequestedEvent(deliverable.getId()));
        return deliverable;
    }

    private Path saveToDisk(UUID projectId, UUID teamId, String originalFilename, MultipartFile file) {
        try {
            Path dir = Path.of(uploadProperties.dir(), projectId.toString(), teamId.toString());
            Files.createDirectories(dir);
            String storedFilename = UUID.randomUUID() + "_" + sanitizeFilename(originalFilename);
            Path target = dir.resolve(storedFilename);
            file.transferTo(target);
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("파일 저장에 실패했습니다: " + originalFilename, e);
        }
    }

    private static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "unnamed";
        }
        String nameOnly = Path.of(filename).getFileName().toString();
        return nameOnly.replaceAll("[^a-zA-Z0-9._\\-가-힣]", "_");
    }

    private static Deliverable.FileType resolveFileType(String originalFilename) {
        String extension = extractExtension(originalFilename);
        return switch (extension) {
            case "docx" -> Deliverable.FileType.DOCX;
            case "xlsx" -> Deliverable.FileType.XLSX;
            case "pptx" -> Deliverable.FileType.PPTX;
            case "hwp", "hwpx" ->
                    throw new UnsupportedFileTypeException("HWP/HWPX 형식은 추후 지원 예정입니다: " + originalFilename);
            default -> throw new UnsupportedFileTypeException("지원하지 않는 파일 형식입니다(docx/xlsx/pptx만 지원): " + originalFilename);
        };
    }

    private static String extractExtension(String filename) {
        if (filename == null) {
            throw new UnsupportedFileTypeException("파일명이 없습니다.");
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            throw new UnsupportedFileTypeException("파일 확장자를 확인할 수 없습니다: " + filename);
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}

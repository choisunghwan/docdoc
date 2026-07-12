package kr.ddokddok.deliverable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.deliverable.dto.DeliverableDetailResponse;
import kr.ddokddok.deliverable.dto.DeliverableSummaryResponse;
import kr.ddokddok.deliverable.dto.UploadResultItem;
import kr.ddokddok.user.User;
import kr.ddokddok.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class DeliverableController {

    private final DeliverableService deliverableService;
    private final UserRepository userRepository;

    @PostMapping(value = "/api/teams/{teamId}/deliverables", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<UploadResultItem>> upload(@PathVariable UUID teamId,
                                                           @RequestParam("files") List<MultipartFile> files,
                                                           Authentication authentication) {
        deliverableService.assertCanManageTeam(authentication.getName(), teamId);
        UUID uploadedBy = currentUserId(authentication);
        List<UploadResultItem> results = files.stream()
                .map(file -> {
                    try {
                        Deliverable deliverable = deliverableService.upload(teamId, file, uploadedBy);
                        return UploadResultItem.success(file.getOriginalFilename(),
                                DeliverableSummaryResponse.of(deliverable, authentication.getName()));
                    } catch (Exception e) {
                        return UploadResultItem.failure(file.getOriginalFilename(), e.getMessage());
                    }
                })
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(results);
    }

    @GetMapping("/api/teams/{teamId}/deliverables")
    public List<DeliverableSummaryResponse> listByTeam(@PathVariable UUID teamId) {
        return toSummaries(deliverableService.findByTeam(teamId));
    }

    @GetMapping("/api/projects/{projectId}/deliverables")
    public List<DeliverableSummaryResponse> listByProject(@PathVariable UUID projectId) {
        return toSummaries(deliverableService.findByProject(projectId));
    }

    @GetMapping("/api/deliverables/{deliverableId}")
    public DeliverableDetailResponse detail(@PathVariable UUID deliverableId) {
        return DeliverableDetailResponse.of(deliverableService.getOrThrow(deliverableId));
    }

    @DeleteMapping("/api/deliverables/{deliverableId}")
    public ResponseEntity<Void> delete(@PathVariable UUID deliverableId, Authentication authentication) {
        deliverableService.assertCanManageDeliverable(authentication.getName(), deliverableId);
        deliverableService.delete(deliverableId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/deliverables/{deliverableId}/reindex")
    public DeliverableSummaryResponse reindex(@PathVariable UUID deliverableId, Authentication authentication) {
        deliverableService.assertCanManageDeliverable(authentication.getName(), deliverableId);
        Deliverable deliverable = deliverableService.reindex(deliverableId);
        Map<UUID, String> emails = deliverableService.resolveUploaderEmails(List.of(deliverable));
        return DeliverableSummaryResponse.of(deliverable, emails.get(deliverable.getUploadedBy()));
    }

    private List<DeliverableSummaryResponse> toSummaries(List<Deliverable> deliverables) {
        Map<UUID, String> emails = deliverableService.resolveUploaderEmails(deliverables);
        return deliverables.stream()
                .map(d -> DeliverableSummaryResponse.of(d, emails.get(d.getUploadedBy())))
                .toList();
    }

    private UUID currentUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .map(User::getId)
                .orElse(null);
    }
}

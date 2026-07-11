package kr.ddokddok.deliverable;

import java.util.List;
import java.util.UUID;
import kr.ddokddok.deliverable.dto.DeliverableDetailResponse;
import kr.ddokddok.deliverable.dto.DeliverableSummaryResponse;
import kr.ddokddok.deliverable.dto.UploadResultItem;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    @PostMapping(value = "/api/teams/{teamId}/deliverables", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<UploadResultItem>> upload(@PathVariable UUID teamId,
                                                           @RequestParam("files") List<MultipartFile> files) {
        List<UploadResultItem> results = files.stream()
                .map(file -> {
                    try {
                        Deliverable deliverable = deliverableService.upload(teamId, file);
                        return UploadResultItem.success(file.getOriginalFilename(),
                                DeliverableSummaryResponse.of(deliverable));
                    } catch (Exception e) {
                        return UploadResultItem.failure(file.getOriginalFilename(), e.getMessage());
                    }
                })
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(results);
    }

    @GetMapping("/api/teams/{teamId}/deliverables")
    public List<DeliverableSummaryResponse> listByTeam(@PathVariable UUID teamId) {
        return deliverableService.findByTeam(teamId).stream().map(DeliverableSummaryResponse::of).toList();
    }

    @GetMapping("/api/projects/{projectId}/deliverables")
    public List<DeliverableSummaryResponse> listByProject(@PathVariable UUID projectId) {
        return deliverableService.findByProject(projectId).stream().map(DeliverableSummaryResponse::of).toList();
    }

    @GetMapping("/api/deliverables/{deliverableId}")
    public DeliverableDetailResponse detail(@PathVariable UUID deliverableId) {
        return DeliverableDetailResponse.of(deliverableService.getOrThrow(deliverableId));
    }

    @DeleteMapping("/api/deliverables/{deliverableId}")
    public ResponseEntity<Void> delete(@PathVariable UUID deliverableId) {
        deliverableService.delete(deliverableId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/deliverables/{deliverableId}/reindex")
    public DeliverableSummaryResponse reindex(@PathVariable UUID deliverableId) {
        return DeliverableSummaryResponse.of(deliverableService.reindex(deliverableId));
    }
}

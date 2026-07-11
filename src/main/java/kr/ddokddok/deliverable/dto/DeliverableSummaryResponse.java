package kr.ddokddok.deliverable.dto;

import java.time.Instant;
import java.util.UUID;
import kr.ddokddok.deliverable.Deliverable;

public record DeliverableSummaryResponse(
        UUID id,
        UUID projectId,
        UUID teamId,
        String originalFilename,
        Deliverable.FileType fileType,
        long fileSizeBytes,
        Deliverable.ExtractionStatus extractionStatus,
        String extractionError,
        Deliverable.IndexingStatus indexingStatus,
        String indexingError,
        int chunkCount,
        Instant createdAt
) {
    public static DeliverableSummaryResponse of(Deliverable deliverable) {
        return new DeliverableSummaryResponse(
                deliverable.getId(),
                deliverable.getProjectId(),
                deliverable.getTeamId(),
                deliverable.getOriginalFilename(),
                deliverable.getFileType(),
                deliverable.getFileSizeBytes(),
                deliverable.getExtractionStatus(),
                deliverable.getExtractionError(),
                deliverable.getIndexingStatus(),
                deliverable.getIndexingError(),
                deliverable.getChunkCount(),
                deliverable.getCreatedAt()
        );
    }
}

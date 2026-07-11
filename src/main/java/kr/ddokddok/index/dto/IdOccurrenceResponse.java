package kr.ddokddok.index.dto;

import java.time.Instant;
import java.util.UUID;
import kr.ddokddok.index.IdOccurrence;

public record IdOccurrenceResponse(
        UUID id,
        UUID deliverableId,
        String filename,
        String idType,
        String idValue,
        String snippet,
        int chunkIndex,
        Instant createdAt
) {
    public static IdOccurrenceResponse of(IdOccurrence occurrence, String filename) {
        return new IdOccurrenceResponse(
                occurrence.getId(),
                occurrence.getDeliverableId(),
                filename,
                occurrence.getIdType(),
                occurrence.getIdValue(),
                occurrence.getSnippet(),
                occurrence.getChunkIndex(),
                occurrence.getCreatedAt()
        );
    }
}

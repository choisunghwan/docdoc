package kr.ddokddok.org.dto;

import java.time.Instant;
import java.util.UUID;
import kr.ddokddok.org.Project;

public record ProjectSummaryResponse(
        UUID id,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProjectSummaryResponse of(Project project) {
        return new ProjectSummaryResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}

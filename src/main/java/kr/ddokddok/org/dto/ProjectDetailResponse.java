package kr.ddokddok.org.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kr.ddokddok.org.Project;

public record ProjectDetailResponse(
        UUID id,
        String name,
        String description,
        List<TeamResponse> teams,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProjectDetailResponse of(Project project, List<TeamResponse> teams) {
        return new ProjectDetailResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                teams,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}

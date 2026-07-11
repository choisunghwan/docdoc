package kr.ddokddok.org.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kr.ddokddok.org.Team;

public record TeamResponse(
        UUID id,
        UUID projectId,
        String name,
        String icon,
        String description,
        Team.ReferenceScope referenceScope,
        int sortOrder,
        List<AgentResponse> agents,
        Instant createdAt,
        Instant updatedAt
) {
    public static TeamResponse of(Team team, List<AgentResponse> agents) {
        return new TeamResponse(
                team.getId(),
                team.getProjectId(),
                team.getName(),
                team.getIcon(),
                team.getDescription(),
                team.getReferenceScope(),
                team.getSortOrder(),
                agents,
                team.getCreatedAt(),
                team.getUpdatedAt()
        );
    }
}

package kr.ddokddok.org.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kr.ddokddok.org.Agent;

public record AgentResponse(
        UUID id,
        UUID teamId,
        String name,
        String icon,
        String description,
        String systemPrompt,
        Agent.DataSourceStrategy dataSourceStrategy,
        int sortOrder,
        List<String> suggestedQuestions,
        Instant createdAt,
        Instant updatedAt
) {
    public static AgentResponse of(Agent agent) {
        return new AgentResponse(
                agent.getId(),
                agent.getTeamId(),
                agent.getName(),
                agent.getIcon(),
                agent.getDescription(),
                agent.getSystemPrompt(),
                agent.getDataSourceStrategy(),
                agent.getSortOrder(),
                agent.getSuggestedQuestions(),
                agent.getCreatedAt(),
                agent.getUpdatedAt()
        );
    }
}

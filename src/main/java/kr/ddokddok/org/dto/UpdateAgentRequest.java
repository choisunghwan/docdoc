package kr.ddokddok.org.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import kr.ddokddok.org.Agent;

public record UpdateAgentRequest(
        @NotBlank String name,
        String icon,
        String description,
        String systemPrompt,
        Agent.DataSourceStrategy dataSourceStrategy,
        List<String> suggestedQuestions
) {
}

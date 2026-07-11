package kr.ddokddok.org.seed;

import java.util.List;
import kr.ddokddok.org.Agent;

public record AgentTemplate(
        String name,
        String icon,
        String description,
        String systemPrompt,
        Agent.DataSourceStrategy dataSourceStrategy,
        List<String> suggestedQuestions
) {
}

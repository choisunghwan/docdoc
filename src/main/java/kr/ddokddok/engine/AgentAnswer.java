package kr.ddokddok.engine;

import java.util.List;

public record AgentAnswer(String answer, List<SourceReference> sources) {

    public static AgentAnswer withoutSources(String answer) {
        return new AgentAnswer(answer, List.of());
    }
}

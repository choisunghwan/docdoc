package kr.ddokddok.org.dto;

import java.util.List;
import kr.ddokddok.engine.AgentAnswer;
import kr.ddokddok.engine.SourceReference;

public record AskAgentResponse(String answer, List<SourceReference> sources) {

    public static AskAgentResponse of(AgentAnswer agentAnswer) {
        return new AskAgentResponse(agentAnswer.answer(), agentAnswer.sources());
    }
}

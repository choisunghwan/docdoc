package kr.ddokddok.org;

import jakarta.validation.Valid;
import java.util.UUID;
import kr.ddokddok.engine.AgentExecutionService;
import kr.ddokddok.org.dto.AgentResponse;
import kr.ddokddok.org.dto.AskAgentRequest;
import kr.ddokddok.org.dto.AskAgentResponse;
import kr.ddokddok.org.dto.CreateAgentRequest;
import kr.ddokddok.org.dto.UpdateAgentRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final AgentExecutionService agentExecutionService;

    @PostMapping("/api/teams/{teamId}/agents")
    public ResponseEntity<AgentResponse> create(@PathVariable UUID teamId,
                                                 @Valid @RequestBody CreateAgentRequest request) {
        Agent agent = agentService.addAgent(teamId, request.name(), request.icon(), request.description(),
                request.systemPrompt(), request.dataSourceStrategy(), request.suggestedQuestions());
        return ResponseEntity.status(HttpStatus.CREATED).body(AgentResponse.of(agent));
    }

    @GetMapping("/api/agents/{agentId}")
    public AgentResponse detail(@PathVariable UUID agentId) {
        return AgentResponse.of(agentService.getOrThrow(agentId));
    }

    @PatchMapping("/api/agents/{agentId}")
    public AgentResponse update(@PathVariable UUID agentId, @Valid @RequestBody UpdateAgentRequest request) {
        Agent agent = agentService.update(agentId, request.name(), request.icon(), request.description(),
                request.systemPrompt(), request.dataSourceStrategy(), request.suggestedQuestions());
        return AgentResponse.of(agent);
    }

    @DeleteMapping("/api/agents/{agentId}")
    public ResponseEntity<Void> delete(@PathVariable UUID agentId) {
        agentService.delete(agentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/agents/{agentId}/ask")
    public AskAgentResponse ask(@PathVariable UUID agentId, @Valid @RequestBody AskAgentRequest request) {
        return AskAgentResponse.of(agentExecutionService.ask(agentId, request.question()));
    }
}

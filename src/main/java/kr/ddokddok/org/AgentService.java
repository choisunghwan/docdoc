package kr.ddokddok.org;

import java.util.List;
import java.util.UUID;
import kr.ddokddok.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgentService {

    private final AgentRepository agentRepository;
    private final TeamRepository teamRepository;

    public List<Agent> findByTeam(UUID teamId) {
        return agentRepository.findByTeamIdOrderBySortOrderAsc(teamId);
    }

    public Agent getOrThrow(UUID agentId) {
        return agentRepository.findById(agentId)
                .orElseThrow(() -> new NotFoundException("비서를 찾을 수 없습니다: " + agentId));
    }

    @Transactional
    public Agent addAgent(UUID teamId, String name, String icon, String description, String systemPrompt,
                           Agent.DataSourceStrategy dataSourceStrategy, List<String> suggestedQuestions) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("팀을 찾을 수 없습니다: " + teamId);
        }
        int nextSortOrder = (int) agentRepository.countByTeamId(teamId);
        Agent agent = new Agent(teamId, name, icon, description, systemPrompt, dataSourceStrategy,
                nextSortOrder, suggestedQuestions);
        return agentRepository.save(agent);
    }

    @Transactional
    public Agent update(UUID agentId, String name, String icon, String description, String systemPrompt,
                         Agent.DataSourceStrategy dataSourceStrategy, List<String> suggestedQuestions) {
        Agent agent = getOrThrow(agentId);
        agent.update(name, icon, description, systemPrompt, dataSourceStrategy, suggestedQuestions);
        return agent;
    }

    @Transactional
    public void delete(UUID agentId) {
        if (!agentRepository.existsById(agentId)) {
            throw new NotFoundException("비서를 찾을 수 없습니다: " + agentId);
        }
        agentRepository.deleteById(agentId);
    }
}

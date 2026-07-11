package kr.ddokddok.engine;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import kr.ddokddok.common.NotFoundException;
import kr.ddokddok.org.Agent;
import kr.ddokddok.org.AgentRepository;
import kr.ddokddok.org.Team;
import kr.ddokddok.org.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 비서 실행 엔진. 비서의 dataSourceStrategy에 맞는 AgentResponseStrategy를 찾아 위임한다.
 * 새 전략이 추가되면(스프링 빈으로 등록되는 것만으로) 여기 코드를 고칠 필요가 없다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgentExecutionService {

    private final AgentRepository agentRepository;
    private final TeamRepository teamRepository;
    private final List<AgentResponseStrategy> strategies;

    private Map<Agent.DataSourceStrategy, AgentResponseStrategy> strategyByType;

    @PostConstruct
    void init() {
        strategyByType = strategies.stream()
                .collect(Collectors.toMap(AgentResponseStrategy::supports, s -> s));
    }

    public AgentAnswer ask(UUID agentId, String question) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new NotFoundException("비서를 찾을 수 없습니다: " + agentId));
        Team team = teamRepository.findById(agent.getTeamId())
                .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + agent.getTeamId()));

        AgentResponseStrategy strategy = strategyByType.get(agent.getDataSourceStrategy());
        if (strategy == null) {
            throw new IllegalStateException("지원하지 않는 데이터소스 전략입니다: " + agent.getDataSourceStrategy());
        }
        return strategy.answer(agent, team, question);
    }
}

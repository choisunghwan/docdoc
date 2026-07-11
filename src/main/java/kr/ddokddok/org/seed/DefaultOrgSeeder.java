package kr.ddokddok.org.seed;

import java.util.UUID;
import kr.ddokddok.org.Agent;
import kr.ddokddok.org.AgentRepository;
import kr.ddokddok.org.Team;
import kr.ddokddok.org.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 프로젝트 생성 시 기본 팀·비서 조직도를 자동으로 만든다.
 * 실제 팀/비서 목록은 DefaultOrgTemplateLoader가 읽은 YAML 데이터에서 오며,
 * 이 클래스는 그 데이터를 순회하며 엔티티를 저장하는 역할만 한다(팀/비서 이름을 코드에 하드코딩하지 않음).
 */
@Component
@RequiredArgsConstructor
public class DefaultOrgSeeder {

    private final DefaultOrgTemplateLoader templateLoader;
    private final TeamRepository teamRepository;
    private final AgentRepository agentRepository;

    @Transactional
    public void seed(UUID projectId) {
        DefaultOrgTemplate template = templateLoader.get();
        int teamSortOrder = 0;
        for (TeamTemplate teamTemplate : template.teams()) {
            Team team = new Team(
                    projectId,
                    teamTemplate.name(),
                    teamTemplate.icon(),
                    teamTemplate.description(),
                    teamTemplate.referenceScope(),
                    teamSortOrder++
            );
            teamRepository.save(team);

            int agentSortOrder = 0;
            for (AgentTemplate agentTemplate : teamTemplate.agents()) {
                Agent agent = new Agent(
                        team.getId(),
                        agentTemplate.name(),
                        agentTemplate.icon(),
                        agentTemplate.description(),
                        agentTemplate.systemPrompt(),
                        agentTemplate.dataSourceStrategy(),
                        agentSortOrder++,
                        agentTemplate.suggestedQuestions()
                );
                agentRepository.save(agent);
            }
        }
    }
}

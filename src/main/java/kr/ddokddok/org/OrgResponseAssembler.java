package kr.ddokddok.org;

import java.util.List;
import kr.ddokddok.org.dto.AgentResponse;
import kr.ddokddok.org.dto.ProjectDetailResponse;
import kr.ddokddok.org.dto.TeamResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Project/Team/Agent 엔티티를 중첩된 응답 DTO 트리로 조립한다.
 */
@Component
@RequiredArgsConstructor
public class OrgResponseAssembler {

    private final TeamService teamService;
    private final AgentService agentService;

    public ProjectDetailResponse toProjectDetail(Project project) {
        List<TeamResponse> teams = teamService.findByProject(project.getId()).stream()
                .map(this::toTeamResponse)
                .toList();
        return ProjectDetailResponse.of(project, teams);
    }

    public TeamResponse toTeamResponse(Team team) {
        List<AgentResponse> agents = agentService.findByTeam(team.getId()).stream()
                .map(AgentResponse::of)
                .toList();
        return TeamResponse.of(team, agents);
    }
}

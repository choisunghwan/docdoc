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
public class TeamService {

    private final TeamRepository teamRepository;
    private final ProjectRepository projectRepository;

    public List<Team> findByProject(UUID projectId) {
        return teamRepository.findByProjectIdOrderBySortOrderAsc(projectId);
    }

    public Team getOrThrow(UUID teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + teamId));
    }

    @Transactional
    public Team addTeam(UUID projectId, String name, String icon, String description,
                         Team.ReferenceScope referenceScope) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("프로젝트를 찾을 수 없습니다: " + projectId);
        }
        int nextSortOrder = (int) teamRepository.countByProjectId(projectId);
        Team team = new Team(projectId, name, icon, description, referenceScope, nextSortOrder);
        return teamRepository.save(team);
    }

    @Transactional
    public Team update(UUID teamId, String name, String icon, String description,
                        Team.ReferenceScope referenceScope) {
        Team team = getOrThrow(teamId);
        team.update(name, icon, description, referenceScope);
        return team;
    }

    @Transactional
    public void delete(UUID teamId) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("팀을 찾을 수 없습니다: " + teamId);
        }
        teamRepository.deleteById(teamId);
    }
}

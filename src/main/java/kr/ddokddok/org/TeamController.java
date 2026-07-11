package kr.ddokddok.org;

import jakarta.validation.Valid;
import java.util.UUID;
import kr.ddokddok.org.dto.CreateTeamRequest;
import kr.ddokddok.org.dto.TeamResponse;
import kr.ddokddok.org.dto.UpdateTeamRequest;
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
public class TeamController {

    private final TeamService teamService;
    private final OrgResponseAssembler orgResponseAssembler;

    @PostMapping("/api/projects/{projectId}/teams")
    public ResponseEntity<TeamResponse> create(@PathVariable UUID projectId,
                                                @Valid @RequestBody CreateTeamRequest request) {
        Team team = teamService.addTeam(projectId, request.name(), request.icon(), request.description(),
                request.referenceScope());
        return ResponseEntity.status(HttpStatus.CREATED).body(orgResponseAssembler.toTeamResponse(team));
    }

    @GetMapping("/api/teams/{teamId}")
    public TeamResponse detail(@PathVariable UUID teamId) {
        return orgResponseAssembler.toTeamResponse(teamService.getOrThrow(teamId));
    }

    @PatchMapping("/api/teams/{teamId}")
    public TeamResponse update(@PathVariable UUID teamId, @Valid @RequestBody UpdateTeamRequest request) {
        Team team = teamService.update(teamId, request.name(), request.icon(), request.description(),
                request.referenceScope());
        return orgResponseAssembler.toTeamResponse(team);
    }

    @DeleteMapping("/api/teams/{teamId}")
    public ResponseEntity<Void> delete(@PathVariable UUID teamId) {
        teamService.delete(teamId);
        return ResponseEntity.noContent().build();
    }
}

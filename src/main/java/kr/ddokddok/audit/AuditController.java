package kr.ddokddok.audit;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/api/projects/{projectId}/audit")
    public AuditReport auditProject(@PathVariable UUID projectId) {
        return auditService.auditProject(projectId);
    }

    @GetMapping("/api/teams/{teamId}/audit")
    public AuditReport auditTeam(@PathVariable UUID teamId) {
        return auditService.auditTeam(teamId);
    }
}

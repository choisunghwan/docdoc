package kr.ddokddok.org;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import kr.ddokddok.org.dto.CreateProjectRequest;
import kr.ddokddok.org.dto.ProjectDetailResponse;
import kr.ddokddok.org.dto.ProjectSummaryResponse;
import kr.ddokddok.org.dto.UpdateProjectRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final OrgResponseAssembler orgResponseAssembler;

    @PostMapping
    public ResponseEntity<ProjectDetailResponse> create(@Valid @RequestBody CreateProjectRequest request) {
        Project project = projectService.create(request.name(), request.description());
        return ResponseEntity.status(HttpStatus.CREATED).body(orgResponseAssembler.toProjectDetail(project));
    }

    @GetMapping
    public List<ProjectSummaryResponse> list() {
        return projectService.findAll().stream().map(ProjectSummaryResponse::of).toList();
    }

    @GetMapping("/{projectId}")
    public ProjectDetailResponse detail(@PathVariable UUID projectId) {
        Project project = projectService.getOrThrow(projectId);
        return orgResponseAssembler.toProjectDetail(project);
    }

    @PatchMapping("/{projectId}")
    public ProjectDetailResponse update(@PathVariable UUID projectId,
                                         @Valid @RequestBody UpdateProjectRequest request) {
        Project project = projectService.update(projectId, request.name(), request.description());
        return orgResponseAssembler.toProjectDetail(project);
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId) {
        projectService.delete(projectId);
        return ResponseEntity.noContent().build();
    }
}

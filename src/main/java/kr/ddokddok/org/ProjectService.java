package kr.ddokddok.org;

import java.util.List;
import java.util.UUID;
import kr.ddokddok.common.NotFoundException;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.deliverable.DeliverableService;
import kr.ddokddok.org.seed.DefaultOrgSeeder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final DefaultOrgSeeder defaultOrgSeeder;
    private final DeliverableRepository deliverableRepository;
    private final DeliverableService deliverableService;

    @Transactional
    public Project create(String name, String description) {
        Project project = new Project(name, description);
        projectRepository.save(project);
        defaultOrgSeeder.seed(project.getId());
        return project;
    }

    public List<Project> findAll() {
        return projectRepository.findAll();
    }

    public Project getOrThrow(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("프로젝트를 찾을 수 없습니다: " + projectId));
    }

    @Transactional
    public Project update(UUID projectId, String name, String description) {
        Project project = getOrThrow(projectId);
        project.update(name, description);
        return project;
    }

    @Transactional
    public void delete(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("프로젝트를 찾을 수 없습니다: " + projectId);
        }
        for (Deliverable deliverable : deliverableRepository.findByProjectIdOrderByCreatedAtDesc(projectId)) {
            deliverableService.delete(deliverable.getId());
        }
        projectRepository.deleteById(projectId);
    }
}

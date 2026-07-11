package kr.ddokddok.deliverable;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliverableRepository extends JpaRepository<Deliverable, UUID> {

    List<Deliverable> findByTeamIdOrderByCreatedAtDesc(UUID teamId);

    List<Deliverable> findByProjectIdOrderByCreatedAtDesc(UUID projectId);
}

package kr.ddokddok.org;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    List<Team> findByProjectIdOrderBySortOrderAsc(UUID projectId);

    long countByProjectId(UUID projectId);
}

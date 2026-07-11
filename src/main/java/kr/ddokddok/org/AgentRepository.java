package kr.ddokddok.org;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRepository extends JpaRepository<Agent, UUID> {

    List<Agent> findByTeamIdOrderBySortOrderAsc(UUID teamId);

    long countByTeamId(UUID teamId);
}

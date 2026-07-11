package kr.ddokddok.index;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdOccurrenceRepository extends JpaRepository<IdOccurrence, UUID> {

    List<IdOccurrence> findByDeliverableIdOrderByChunkIndexAsc(UUID deliverableId);

    List<IdOccurrence> findByProjectIdAndIdValueOrderByCreatedAtDesc(UUID projectId, String idValue);

    List<IdOccurrence> findByTeamIdAndIdValueOrderByCreatedAtDesc(UUID teamId, String idValue);

    List<IdOccurrence> findByProjectId(UUID projectId);

    List<IdOccurrence> findByTeamId(UUID teamId);

    void deleteByDeliverableId(UUID deliverableId);
}

package kr.ddokddok.index;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.index.dto.IdOccurrenceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ID 인덱스 조회. "이 ID/기능이 어느 문서에 있지?"에 답하는 연계 도우미의
 * 정확 매칭 기반이 되는 조회 기능이다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IdIndexQueryService {

    private final IdOccurrenceRepository idOccurrenceRepository;
    private final DeliverableRepository deliverableRepository;

    public List<IdOccurrenceResponse> byDeliverable(UUID deliverableId) {
        Deliverable deliverable = deliverableRepository.findById(deliverableId).orElse(null);
        String filename = deliverable == null ? null : deliverable.getOriginalFilename();
        return idOccurrenceRepository.findByDeliverableIdOrderByChunkIndexAsc(deliverableId).stream()
                .map(o -> IdOccurrenceResponse.of(o, filename))
                .toList();
    }

    public List<IdOccurrenceResponse> byProjectAndIdValue(UUID projectId, String idValue) {
        List<IdOccurrence> occurrences =
                idOccurrenceRepository.findByProjectIdAndIdValueOrderByCreatedAtDesc(projectId, idValue);
        Map<UUID, String> filenames = deliverableRepository
                .findAllById(occurrences.stream().map(IdOccurrence::getDeliverableId).distinct().toList())
                .stream()
                .collect(java.util.stream.Collectors.toMap(Deliverable::getId, Deliverable::getOriginalFilename));
        return occurrences.stream()
                .map(o -> IdOccurrenceResponse.of(o, filenames.get(o.getDeliverableId())))
                .toList();
    }
}

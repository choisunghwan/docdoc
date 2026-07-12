package kr.ddokddok.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.embedding.EmbeddingClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 산출물 원문을 ID 추출 + 청킹 + 임베딩 + Chroma 적재까지 처리하는 인덱싱 파이프라인.
 * 업로드/재인덱싱 요청 트랜잭션이 커밋된 뒤 비동기로 실행되므로 업로드 응답은 즉시 돌아가고,
 * 화면은 산출물의 indexingStatus(PENDING/INDEXED/FAILED)를 폴링해서 진행 상태를 보여준다.
 * 실패해도 예외를 던지지 않고 indexingStatus를 FAILED로 남긴다(업로드 자체는 실패시키지 않는다).
 *
 * 임베딩 서버 호출(embedBatch)은 큰 문서일수록 몇 분씩 걸릴 수 있어서, 이 구간을 DB
 * 트랜잭션 안에 두면 그동안 다른 트랜잭션이나 스키마 변경(ALTER TABLE 등)이 락 대기로
 * 멈춰버린다. 그래서 이 클래스는 의도적으로 클래스 레벨 @Transactional을 쓰지 않고,
 * 레포지토리 호출마다 짧게 끊어서 트랜잭션을 잡는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IndexingService {

    private final TextChunker textChunker;
    private final IdExtractor idExtractor;
    private final EmbeddingClient embeddingClient;
    private final ChromaClient chromaClient;
    private final ChromaProperties chromaProperties;
    private final IdOccurrenceRepository idOccurrenceRepository;
    private final DeliverableRepository deliverableRepository;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onIndexingRequested(IndexingRequestedEvent event) {
        UUID deliverableId = event.deliverableId();
        Deliverable deliverable = deliverableRepository.findById(deliverableId).orElse(null);
        if (deliverable == null || deliverable.getExtractionStatus() != Deliverable.ExtractionStatus.SUCCESS) {
            return;
        }

        try {
            List<String> chunks = textChunker.chunk(deliverable.getExtractedText());
            if (chunks.isEmpty()) {
                markIndexed(deliverableId, 0);
                return;
            }

            List<IdOccurrence> occurrences = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                for (IdExtractor.Match match : idExtractor.extract(chunks.get(i))) {
                    occurrences.add(new IdOccurrence(
                            deliverableId, deliverable.getTeamId(), deliverable.getProjectId(),
                            match.idType(), match.idValue(), match.snippet(), i
                    ));
                }
            }

            // 여기부터 embedBatch 호출까지는 DB 트랜잭션을 잡지 않는다(외부 호출이라 오래 걸릴 수 있음).
            List<float[]> embeddings = embeddingClient.embedBatch(chunks);

            List<String> ids = new ArrayList<>();
            List<Map<String, Object>> metadatas = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                ids.add(deliverableId + "::" + i);
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("projectId", deliverable.getProjectId().toString());
                metadata.put("teamId", deliverable.getTeamId().toString());
                metadata.put("deliverableId", deliverableId.toString());
                metadata.put("filename", deliverable.getOriginalFilename());
                metadata.put("fileType", deliverable.getFileType().name());
                metadata.put("chunkIndex", i);
                metadatas.add(metadata);
            }

            chromaClient.deleteByDeliverable(chromaProperties.deliverableCollectionName(), deliverableId);
            chromaClient.upsertChunks(chromaProperties.deliverableCollectionName(), ids, embeddings, chunks, metadatas);

            idOccurrenceRepository.deleteByDeliverableId(deliverableId);
            idOccurrenceRepository.saveAll(occurrences);
            markIndexed(deliverableId, chunks.size());
        } catch (Exception e) {
            log.warn("산출물 인덱싱 실패: deliverableId={}", deliverableId, e);
            markIndexingFailed(deliverableId, e.getMessage());
        }
    }

    private void markIndexed(UUID deliverableId, int chunkCount) {
        deliverableRepository.findById(deliverableId).ifPresent(d -> {
            d.markIndexed(chunkCount);
            deliverableRepository.save(d);
        });
    }

    private void markIndexingFailed(UUID deliverableId, String errorMessage) {
        deliverableRepository.findById(deliverableId).ifPresent(d -> {
            d.markIndexingFailed(errorMessage);
            deliverableRepository.save(d);
        });
    }

    /**
     * 산출물 삭제 시 Chroma에 남은 청크도 함께 정리한다. Chroma가 꺼져 있어도
     * 산출물 삭제 자체는 실패시키지 않는다(DB의 ID 인덱스는 FK cascade로 이미 정리됨).
     */
    public void deleteIndex(UUID deliverableId) {
        try {
            chromaClient.deleteByDeliverable(chromaProperties.deliverableCollectionName(), deliverableId);
        } catch (Exception e) {
            log.warn("Chroma 인덱스 삭제 실패: deliverableId={}", deliverableId, e);
        }
    }
}

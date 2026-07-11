package kr.ddokddok.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.embedding.EmbeddingClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 산출물 원문을 ID 추출 + 청킹 + 임베딩 + Chroma 적재까지 처리하는 인덱싱 파이프라인.
 * 업로드 성공 직후 자동으로 호출되며, 실패해도 예외를 던지지 않고 산출물의
 * indexingStatus를 FAILED로 남긴다(업로드 자체는 실패시키지 않는다).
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

    @Transactional
    public void index(Deliverable deliverable) {
        if (deliverable.getExtractionStatus() != Deliverable.ExtractionStatus.SUCCESS) {
            return;
        }
        try {
            List<String> chunks = textChunker.chunk(deliverable.getExtractedText());
            if (chunks.isEmpty()) {
                deliverable.markIndexed(0);
                return;
            }

            idOccurrenceRepository.deleteByDeliverableId(deliverable.getId());
            List<IdOccurrence> occurrences = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                for (IdExtractor.Match match : idExtractor.extract(chunks.get(i))) {
                    occurrences.add(new IdOccurrence(
                            deliverable.getId(), deliverable.getTeamId(), deliverable.getProjectId(),
                            match.idType(), match.idValue(), match.snippet(), i
                    ));
                }
            }
            idOccurrenceRepository.saveAll(occurrences);

            List<float[]> embeddings = embeddingClient.embedBatch(chunks);

            List<String> ids = new ArrayList<>();
            List<Map<String, Object>> metadatas = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                ids.add(deliverable.getId() + "::" + i);
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("projectId", deliverable.getProjectId().toString());
                metadata.put("teamId", deliverable.getTeamId().toString());
                metadata.put("deliverableId", deliverable.getId().toString());
                metadata.put("filename", deliverable.getOriginalFilename());
                metadata.put("fileType", deliverable.getFileType().name());
                metadata.put("chunkIndex", i);
                metadatas.add(metadata);
            }

            chromaClient.deleteByDeliverable(chromaProperties.deliverableCollectionName(), deliverable.getId());
            chromaClient.upsertChunks(chromaProperties.deliverableCollectionName(), ids, embeddings, chunks, metadatas);

            deliverable.markIndexed(chunks.size());
        } catch (Exception e) {
            log.warn("산출물 인덱싱 실패: deliverableId={}", deliverable.getId(), e);
            deliverable.markIndexingFailed(e.getMessage());
        }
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

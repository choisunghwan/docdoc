package kr.ddokddok.index;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Chroma 벡터 스토어 HTTP 클라이언트(v2 API, chroma 1.x 기준: 컬렉션이 tenant/database 하위에 있다).
 * 산출물은 프로젝트 전체가 하나의 컬렉션을 공유하고, 팀/프로젝트 스코프는
 * 청크 메타데이터(teamId, projectId)와 조회 시의 where 필터로 구분한다.
 */
@Component
public class ChromaClient {

    private final RestClient restClient;
    private final String tenant;
    private final String database;
    private final ConcurrentHashMap<String, String> collectionIdCache = new ConcurrentHashMap<>();

    public ChromaClient(RestClient.Builder restClientBuilder, ChromaProperties properties) {
        this.restClient = restClientBuilder.baseUrl(properties.endpoint()).build();
        this.tenant = properties.tenantOrDefault();
        this.database = properties.databaseOrDefault();
    }

    public void upsertChunks(String collectionName, List<String> ids, List<float[]> embeddings,
                              List<String> documents, List<Map<String, Object>> metadatas) {
        String collectionId = resolveCollectionId(collectionName);
        restClient.post()
                .uri("/api/v2/tenants/{tenant}/databases/{database}/collections/{id}/upsert", tenant, database, collectionId)
                .body(new UpsertRequest(ids, embeddings, metadatas, documents))
                .retrieve()
                .toBodilessEntity();
    }

    public List<QueryMatch> query(String collectionName, float[] queryEmbedding, int nResults,
                                   Map<String, Object> where) {
        String collectionId = resolveCollectionId(collectionName);
        QueryResponse response = restClient.post()
                .uri("/api/v2/tenants/{tenant}/databases/{database}/collections/{id}/query", tenant, database, collectionId)
                .body(new QueryRequest(List.of(queryEmbedding), nResults, where))
                .retrieve()
                .body(QueryResponse.class);
        return toMatches(response);
    }

    public void deleteByDeliverable(String collectionName, UUID deliverableId) {
        String collectionId = resolveCollectionId(collectionName);
        restClient.post()
                .uri("/api/v2/tenants/{tenant}/databases/{database}/collections/{id}/delete", tenant, database, collectionId)
                .body(new DeleteRequest(null, Map.of("deliverableId", deliverableId.toString())))
                .retrieve()
                .toBodilessEntity();
    }

    private String resolveCollectionId(String name) {
        return collectionIdCache.computeIfAbsent(name, this::getOrCreateCollection);
    }

    private String getOrCreateCollection(String name) {
        // collections/{crn} 단건 조회 엔드포인트는 이 서버 버전에서 응답 없이 연결을 끊어버려
        // 대신 컬렉션 목록을 조회해 이름으로 찾는다.
        List<CollectionInfo> collections = restClient.get()
                .uri("/api/v2/tenants/{tenant}/databases/{database}/collections", tenant, database)
                .retrieve()
                .body(new ParameterizedTypeReference<List<CollectionInfo>>() {
                });
        if (collections != null) {
            for (CollectionInfo info : collections) {
                if (name.equals(info.name())) {
                    return info.id();
                }
            }
        }

        // metadata는 빈 객체({})를 보내면 "Metadata cannot be empty" 오류가 나므로 아예 생략(null)한다.
        CollectionInfo created = restClient.post()
                .uri("/api/v2/tenants/{tenant}/databases/{database}/collections", tenant, database)
                .body(new CreateCollectionRequest(name, null, true))
                .retrieve()
                .body(CollectionInfo.class);
        if (created == null) {
            throw new IllegalStateException("Chroma 컬렉션 생성에 실패했습니다: " + name);
        }
        return created.id();
    }

    private static List<QueryMatch> toMatches(QueryResponse response) {
        List<QueryMatch> matches = new ArrayList<>();
        if (response == null || response.ids() == null || response.ids().isEmpty()) {
            return matches;
        }
        List<String> ids = response.ids().get(0);
        List<String> docs = response.documents() != null && !response.documents().isEmpty()
                ? response.documents().get(0) : List.of();
        List<Map<String, Object>> metas = response.metadatas() != null && !response.metadatas().isEmpty()
                ? response.metadatas().get(0) : List.of();
        List<Double> dists = response.distances() != null && !response.distances().isEmpty()
                ? response.distances().get(0) : List.of();
        for (int i = 0; i < ids.size(); i++) {
            matches.add(new QueryMatch(
                    ids.get(i),
                    i < docs.size() ? docs.get(i) : null,
                    i < metas.size() ? metas.get(i) : Map.of(),
                    i < dists.size() ? dists.get(i) : 0
            ));
        }
        return matches;
    }

    public record QueryMatch(String id, String document, Map<String, Object> metadata, double distance) {
    }

    private record UpsertRequest(List<String> ids, List<float[]> embeddings,
                                  List<Map<String, Object>> metadatas, List<String> documents) {
    }

    private record QueryRequest(@JsonProperty("query_embeddings") List<float[]> queryEmbeddings,
                                 @JsonProperty("n_results") int nResults,
                                 Map<String, Object> where) {
    }

    private record DeleteRequest(List<String> ids, Map<String, Object> where) {
    }

    private record CreateCollectionRequest(String name, Map<String, Object> metadata,
                                             @JsonProperty("get_or_create") boolean getOrCreate) {
    }

    private record CollectionInfo(String id, String name) {
    }

    private record QueryResponse(List<List<String>> ids, List<List<String>> documents,
                                  List<List<Map<String, Object>>> metadatas, List<List<Double>> distances) {
    }
}

package kr.ddokddok.embedding;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 로컬 임베딩 서버(embedding-server/, FastAPI + sentence-transformers, bge-m3)를 사용하는
 * 기본 임베딩 어댑터. 산출물 텍스트가 외부로 나가지 않는다.
 * embedding.provider=local(기본값)일 때 활성화된다.
 */
@Component
@ConditionalOnProperty(prefix = "embedding", name = "provider", havingValue = "local", matchIfMissing = true)
public class LocalEmbeddingAdapter implements EmbeddingClient {

    private final RestClient restClient;

    public LocalEmbeddingAdapter(RestClient.Builder restClientBuilder, EmbeddingProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.local().endpoint())
                .build();
    }

    @Override
    public float[] embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        EmbedResponse response = restClient.post()
                .uri("/embed")
                .body(new EmbedRequest(texts))
                .retrieve()
                .body(EmbedResponse.class);

        if (response == null || response.embeddings() == null) {
            throw new IllegalStateException("로컬 임베딩 서버 응답이 비어 있습니다.");
        }
        return response.embeddings().stream()
                .map(LocalEmbeddingAdapter::toFloatArray)
                .toList();
    }

    private static float[] toFloatArray(List<Double> values) {
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i).floatValue();
        }
        return result;
    }

    private record EmbedRequest(List<String> texts) {
    }

    private record EmbedResponse(List<List<Double>> embeddings) {
    }
}

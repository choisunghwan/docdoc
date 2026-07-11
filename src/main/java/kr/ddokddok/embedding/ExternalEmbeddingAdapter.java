package kr.ddokddok.embedding;

import java.util.Comparator;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 개발 편의를 위한 외부 임베딩 어댑터(OpenAI 호환 embeddings API).
 * embedding.provider=external일 때만 활성화된다. 산출물 보안 원칙상 운영 기본값은 아니다.
 */
@Component
@ConditionalOnProperty(prefix = "embedding", name = "provider", havingValue = "external")
public class ExternalEmbeddingAdapter implements EmbeddingClient {

    private final RestClient restClient;
    private final String model;

    public ExternalEmbeddingAdapter(RestClient.Builder restClientBuilder, EmbeddingProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.external().endpoint())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.external().apiKey())
                .build();
        this.model = properties.external().model();
    }

    @Override
    public float[] embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        EmbeddingApiResponse response = restClient.post()
                .body(new EmbeddingApiRequest(texts, model))
                .retrieve()
                .body(EmbeddingApiResponse.class);

        if (response == null || response.data() == null) {
            throw new IllegalStateException("외부 임베딩 API 응답이 비어 있습니다.");
        }
        return response.data().stream()
                .sorted(Comparator.comparingInt(EmbeddingApiDatum::index))
                .map(datum -> toFloatArray(datum.embedding()))
                .toList();
    }

    private static float[] toFloatArray(List<Double> values) {
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i).floatValue();
        }
        return result;
    }

    private record EmbeddingApiRequest(List<String> input, String model) {
    }

    private record EmbeddingApiResponse(List<EmbeddingApiDatum> data) {
    }

    private record EmbeddingApiDatum(List<Double> embedding, int index) {
    }
}

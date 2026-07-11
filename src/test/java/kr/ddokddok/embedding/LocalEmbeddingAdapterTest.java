package kr.ddokddok.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class LocalEmbeddingAdapterTest {

    @Test
    void embedBatch_sendsTexts_andParsesVectors() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("http://localhost:8001/embed"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.texts[0]", is("안녕")))
                .andExpect(jsonPath("$.texts[1]", is("반가워")))
                .andRespond(withSuccess(
                        "{\"embeddings\": [[0.1, 0.2, 0.3], [0.4, 0.5, 0.6]]}",
                        MediaType.APPLICATION_JSON));

        EmbeddingProperties properties = new EmbeddingProperties("local",
                new EmbeddingProperties.Local("bge-m3", "http://localhost:8001"), null);
        LocalEmbeddingAdapter adapter = new LocalEmbeddingAdapter(builder, properties);

        List<float[]> result = adapter.embedBatch(List.of("안녕", "반가워"));

        assertThat(result).hasSize(2);
        assertThat(result.get(0)).containsExactly(0.1f, 0.2f, 0.3f);
        assertThat(result.get(1)).containsExactly(0.4f, 0.5f, 0.6f);
        server.verify();
    }
}

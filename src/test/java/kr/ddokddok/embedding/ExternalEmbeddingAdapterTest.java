package kr.ddokddok.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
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

class ExternalEmbeddingAdapterTest {

    @Test
    void embedBatch_sendsAuthHeader_andSortsByIndex() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.openai.com/v1/embeddings"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-external-key"))
                .andExpect(jsonPath("$.model", is("text-embedding-3-small")))
                .andExpect(jsonPath("$.input[0]", is("안녕")))
                .andRespond(withSuccess(
                        "{\"data\": [{\"embedding\": [0.4, 0.5], \"index\": 1},"
                                + "{\"embedding\": [0.1, 0.2], \"index\": 0}]}",
                        MediaType.APPLICATION_JSON));

        EmbeddingProperties properties = new EmbeddingProperties("external", null,
                new EmbeddingProperties.External("https://api.openai.com/v1/embeddings",
                        "text-embedding-3-small", "test-external-key"));
        ExternalEmbeddingAdapter adapter = new ExternalEmbeddingAdapter(builder, properties);

        List<float[]> result = adapter.embedBatch(List.of("안녕", "반가워"));

        assertThat(result).hasSize(2);
        assertThat(result.get(0)).containsExactly(0.1f, 0.2f);
        assertThat(result.get(1)).containsExactly(0.4f, 0.5f);
        server.verify();
    }
}

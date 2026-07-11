package kr.ddokddok.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OllamaAdapterTest {

    @Test
    void ask_sendsSystemAndUserMessages_andParsesContent() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("http://localhost:11434/api/chat"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.model", is("exaone3.5")))
                .andExpect(jsonPath("$.stream", is(false)))
                .andExpect(jsonPath("$.messages[0].role", is("system")))
                .andExpect(jsonPath("$.messages[0].content", is("시스템 프롬프트")))
                .andExpect(jsonPath("$.messages[1].role", is("user")))
                .andExpect(jsonPath("$.messages[1].content", is("사용자 질문")))
                .andRespond(withSuccess(
                        "{\"message\": {\"role\": \"assistant\", \"content\": \"테스트 응답\"}}",
                        MediaType.APPLICATION_JSON));

        LlmProperties properties = new LlmProperties("ollama",
                new LlmProperties.Ollama("http://localhost:11434", "exaone3.5"), null);
        OllamaAdapter adapter = new OllamaAdapter(builder, properties);

        String result = adapter.ask("시스템 프롬프트", "사용자 질문");

        assertThat(result).isEqualTo("테스트 응답");
        server.verify();
    }
}

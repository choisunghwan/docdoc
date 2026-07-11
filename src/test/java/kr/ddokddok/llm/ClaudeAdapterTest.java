package kr.ddokddok.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ClaudeAdapterTest {

    @Test
    void ask_sendsAnthropicMessagesFormat_andParsesTextBlocks() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "test-key"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model", is("claude-sonnet-4-6")))
                .andExpect(jsonPath("$.max_tokens", is(4096)))
                .andExpect(jsonPath("$.system", is("시스템 프롬프트")))
                .andExpect(jsonPath("$.messages[0].role", is("user")))
                .andExpect(jsonPath("$.messages[0].content", is("사용자 질문")))
                .andRespond(withSuccess(
                        "{\"content\": [{\"type\": \"text\", \"text\": \"안녕하세요\"}]}",
                        MediaType.APPLICATION_JSON));

        LlmProperties properties = new LlmProperties("claude", null,
                new LlmProperties.Claude("test-key", "claude-sonnet-4-6"));
        ClaudeAdapter adapter = new ClaudeAdapter(builder, properties);

        String result = adapter.ask("시스템 프롬프트", "사용자 질문");

        assertThat(result).isEqualTo("안녕하세요");
        server.verify();
    }
}

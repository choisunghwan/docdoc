package kr.ddokddok.llm;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 로컬 Ollama 서버를 사용하는 기본 LLM 어댑터. 산출물이 외부로 나가지 않는다.
 * llm.provider=ollama(기본값)일 때 활성화된다.
 */
@Component
@ConditionalOnProperty(prefix = "llm", name = "provider", havingValue = "ollama", matchIfMissing = true)
public class OllamaAdapter implements LlmClient {

    private static final String SUMMARIZE_SYSTEM_PROMPT = """
            너는 공공 SI 산출물 요약가다. 주어진 문서 원문에 있는 내용만 근거로 핵심을 간결하게
            요약한다. 원문에 없는 내용은 절대 추가하지 않는다.
            """;

    private final RestClient restClient;
    private final String model;

    public OllamaAdapter(RestClient.Builder restClientBuilder, LlmProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.ollama().endpoint())
                .build();
        this.model = properties.ollama().model();
    }

    @Override
    public String ask(String systemPrompt, String userPrompt) {
        OllamaChatResponse response = restClient.post()
                .uri("/api/chat")
                .body(new OllamaChatRequest(
                        model,
                        List.of(
                                new OllamaMessage("system", systemPrompt),
                                new OllamaMessage("user", userPrompt)
                        ),
                        false
                ))
                .retrieve()
                .body(OllamaChatResponse.class);

        if (response == null || response.message() == null) {
            throw new IllegalStateException("Ollama 응답이 비어 있습니다.");
        }
        return response.message().content();
    }

    @Override
    public String summarize(String documentText) {
        return ask(SUMMARIZE_SYSTEM_PROMPT, documentText);
    }

    private record OllamaChatRequest(String model, List<OllamaMessage> messages, boolean stream) {
    }

    private record OllamaMessage(String role, String content) {
    }

    private record OllamaChatResponse(OllamaMessage message) {
    }
}

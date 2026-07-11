package kr.ddokddok.llm;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 개발 편의를 위한 외부 LLM 어댑터(Anthropic Claude API). llm.provider=claude일 때만 활성화된다.
 * 산출물 보안 원칙상 운영 기본값은 아니며, 개발/검증 단계에서만 사용을 권장한다.
 */
@Component
@ConditionalOnProperty(prefix = "llm", name = "provider", havingValue = "claude")
public class ClaudeAdapter implements LlmClient {

    private static final String ANTHROPIC_API_BASE_URL = "https://api.anthropic.com";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 4096;

    private static final String SUMMARIZE_SYSTEM_PROMPT = """
            너는 공공 SI 산출물 요약가다. 주어진 문서 원문에 있는 내용만 근거로 핵심을 간결하게
            요약한다. 원문에 없는 내용은 절대 추가하지 않는다.
            """;

    private final RestClient restClient;
    private final String model;

    public ClaudeAdapter(RestClient.Builder restClientBuilder, LlmProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(ANTHROPIC_API_BASE_URL)
                .defaultHeader("x-api-key", properties.claude().apiKey())
                .defaultHeader("anthropic-version", ANTHROPIC_VERSION)
                .build();
        this.model = properties.claude().model();
    }

    @Override
    public String ask(String systemPrompt, String userPrompt) {
        ClaudeResponse response = restClient.post()
                .uri("/v1/messages")
                .body(new ClaudeRequest(
                        model,
                        MAX_TOKENS,
                        systemPrompt,
                        List.of(new ClaudeMessage("user", userPrompt))
                ))
                .retrieve()
                .body(ClaudeResponse.class);

        if (response == null || response.content() == null || response.content().isEmpty()) {
            throw new IllegalStateException("Claude 응답이 비어 있습니다.");
        }
        return response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(ClaudeContentBlock::text)
                .reduce("", String::concat);
    }

    @Override
    public String summarize(String documentText) {
        return ask(SUMMARIZE_SYSTEM_PROMPT, documentText);
    }

    private record ClaudeRequest(
            String model,
            @JsonProperty("max_tokens") int maxTokens,
            String system,
            List<ClaudeMessage> messages
    ) {
    }

    private record ClaudeMessage(String role, String content) {
    }

    private record ClaudeResponse(List<ClaudeContentBlock> content) {
    }

    private record ClaudeContentBlock(String type, String text) {
    }
}

package kr.ddokddok.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(String provider, Ollama ollama, Claude claude) {

    public record Ollama(String endpoint, String model) {
    }

    public record Claude(String apiKey, String model) {
    }
}

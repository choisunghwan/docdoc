package kr.ddokddok.embedding;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "embedding")
public record EmbeddingProperties(String provider, Local local, External external) {

    public record Local(String model, String endpoint) {
    }

    public record External(String endpoint, String model, String apiKey) {
    }
}

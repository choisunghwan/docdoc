package kr.ddokddok.index;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ddokddok.indexing")
public record IndexingProperties(Integer chunkSize) {

    public int chunkSizeOrDefault() {
        return chunkSize == null ? 800 : chunkSize;
    }
}

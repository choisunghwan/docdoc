package kr.ddokddok.deliverable;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ddokddok.upload")
public record UploadProperties(String dir) {
}

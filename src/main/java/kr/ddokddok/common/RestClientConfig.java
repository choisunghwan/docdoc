package kr.ddokddok.common;

import java.net.http.HttpClient;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

/**
 * JDK HttpClient는 기본적으로 평문 HTTP에서도 h2c(HTTP/2) 업그레이드를 시도한다.
 * 로컬 개발 서버(예: uvicorn/h11 기반 임베딩 서버)가 이 업그레이드 요청을 제대로
 * 처리하지 못해 커넥션이 재사용될 때 요청 본문이 간헐적으로 유실되는 문제가 있었다.
 * 모든 로컬/외부 HTTP 어댑터가 공유하는 RestClient.Builder에 HTTP/1.1을 강제해 방지한다.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClientCustomizer restClientCustomizer() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        return builder -> builder.requestFactory(new JdkClientHttpRequestFactory(httpClient));
    }
}

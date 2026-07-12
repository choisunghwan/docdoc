package kr.ddokddok.common;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 산출물 인덱싱(임베딩 호출 포함)처럼 시간이 걸리는 작업을 업로드 요청과
 * 분리해서 돌리기 위한 스레드풀. 임베딩 서버가 느려도 동시에 너무 많은
 * 인덱싱이 몰리지 않도록 크기를 작게 제한한다.
 */
@Configuration
public class AsyncConfig {

    @Bean
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("ddokddok-async-");
        executor.initialize();
        return executor;
    }
}

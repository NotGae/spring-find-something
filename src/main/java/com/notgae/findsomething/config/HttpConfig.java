package com.notgae.findsomething.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class HttpConfig {
    @Bean
    public RestClient restClient(RestClient.Builder builder) {
        // 타임아웃 설정을 위한 Factory 생성 (JDK 기본 HttpClient 사용)
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5_000));
        factory.setReadTimeout(Duration.ofSeconds(30_000));

        return builder
                .requestFactory(factory) // 타임아웃 설정 적용
                .build();
    }
}

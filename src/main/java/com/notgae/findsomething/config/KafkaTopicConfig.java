package com.notgae.findsomething.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic policeDataTopic() {
        return TopicBuilder.name("police-data-topic")
                .partitions(3) // ⭐ 핵심: 파티션을 3개로 쪼갭니다!
                .replicas(1)   // 도커 컨테이너가 1대이므로 복제본은 1개
                .build();
    }

    @Bean
    public NewTopic chatMessageTopic() {
        return TopicBuilder.name("chat-message-topic")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
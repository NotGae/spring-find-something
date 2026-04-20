package com.notgae.findsomething.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableCaching // ✅ 스프링 캐싱 기능 활성화
public class CacheConfig {

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Redis 캐시 설정
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofHours(1))
                .disableCachingNullValues()
                // 키 직렬화: String
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                // ✅ 수정된 부분: GenericJackson2JsonRedisSerializer 대신 RedisSerializer.json() 사용
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json()));

        Map<String, RedisCacheConfiguration> customConfigs = new HashMap<>();
        customConfigs.put("policeItems", config.entryTtl(Duration.ofDays(1)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
    }
}

//// 2. 캐시 이름별 개별 설정 (Per-Cache Configuration)
//Map<String, RedisCacheConfiguration> customConfigs = new HashMap<>();
//
//// 예: "shortCache"라는 이름의 캐시는 5분만 유지
//        customConfigs.put("shortCache", defaultConfig.entryTtl(Duration.ofMinutes(5)));
//
//        // 예: "dailyCache"라는 이름의 캐시는 24시간 유지
//        customConfigs.put("dailyCache", defaultConfig.entryTtl(Duration.ofDays(1)));
//
//        // 3. 매니저 생성 시 개별 설정 맵 주입
//        return RedisCacheManager.builder(connectionFactory)
//                .cacheDefaults(defaultConfig) // 기본 설정
//                .withInitialCacheConfigurations(customConfigs) // ✅ 개별 설정 적용
//                .build();
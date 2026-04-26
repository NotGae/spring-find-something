package com.notgae.findsomething.common.redis;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;

    // 🌟 1. Policy Enum에 에러 메시지 추가
    @Getter
    public enum Policy {
        MARKER_IMAGE_UPLOAD(50, null, "하루 마커 이미지 업로드 한도를 초과했습니다."),
        CHAT_IMAGE_UPLOAD(20, Duration.ofMinutes(1), "사진을 너무 빠르게 올리고 있습니다. 잠시 후 다시 시도해주세요."),
        POLICE_SYNC(2, Duration.ofSeconds(10), "동기화 요청이 너무 많습니다. 1분 후에 다시 시도해주세요."),
        CHAT_SEND(4, Duration.ofSeconds(5), "메시지를 너무 빠르게 보내고 있습니다. 잠시 후 다시 시도해주세요.");

        private final int maxRequests;
        private final Duration duration;
        private final String errorMessage; // 🌟 추가됨

        Policy(int maxRequests, Duration duration, String errorMessage) {
            this.maxRequests = maxRequests;
            this.duration = duration;
            this.errorMessage = errorMessage;
        }
    }

    // 🌟 2. boolean 반환 대신 바로 예외를 던지는 checkAllowed 메서드
    public void checkAllowed(Policy policy, String identifier, int weight) {
        String redisKey = "rate_limit:" + policy.name() + ":" + identifier;

        Long currentRequests = redisTemplate.opsForValue().increment(redisKey, weight);

        if (currentRequests != null && currentRequests == weight) {
            Duration ttl = (policy.getDuration() == null) ? getTtlUntilMidnight() : policy.getDuration();
            redisTemplate.expire(redisKey, ttl);
        }

        // 제한 초과 시 Enum에 정의된 에러 메시지와 함께 429 에러 발생!
        if (currentRequests == null || currentRequests > policy.getMaxRequests()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, policy.getErrorMessage());
        }
    }

    public void checkAllowed(Policy policy, String identifier) {
        checkAllowed(policy, identifier, 1);
    }

    private Duration getTtlUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, midnight);
    }
}
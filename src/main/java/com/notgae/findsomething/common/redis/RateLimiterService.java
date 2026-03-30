package com.notgae.findsomething.common.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;

    private static final int MAX_UPLOADS_PER_DAY = 30;

    public boolean isAllowedToRequestPresignedUrl(Long memberId) {
        String key = "s3:upload:limit:member:" + memberId;

        // 1. atomic increment (동시성 해결)
        Long count = redisTemplate.opsForValue().increment(key);

        // 2. TTL 설정 (처음 요청 시)
        if (count != null && count == 1) {
            redisTemplate.expire(key, getTtlUntilMidnight());
        }

        // 3. 제한 체크
        return count != null && count <= MAX_UPLOADS_PER_DAY;
    }

    // "오늘 자정까지" TTL 계산
    private Duration getTtlUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, midnight);
    }
}
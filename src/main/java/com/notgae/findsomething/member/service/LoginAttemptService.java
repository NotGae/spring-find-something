package com.notgae.findsomething.member.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final StringRedisTemplate redisTemplate;

    private static final int MAX_ATTEMPTS = 5; // 최대 실패 허용 횟수
    private static final long LOCK_TIME_DURATION = 30; // 차단 시간 (분)
    private static final String KEY_PREFIX = "login:fail:user:";

    // 1. 로그인 실패 시 카운트 증가
    public void loginFailed(String username) {
        String key = KEY_PREFIX + username;
        Long attempts = redisTemplate.opsForValue().increment(key);

        // 처음 실패했을 때 (카운트가 1이 되었을 때) TTL(만료 시간) 30분 설정
        if (attempts != null && attempts == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(LOCK_TIME_DURATION));
        }
    }

    // 2. 로그인 성공 시 카운트 초기화 (Redis에서 키 삭제)
    public void loginSucceeded(String username) {
        redisTemplate.delete(KEY_PREFIX + username);
    }

    // 3. 차단 여부 확인 (5회 이상 실패했는지)
    public boolean isBlocked(String username) {
        String key = KEY_PREFIX + username;
        String attempts = redisTemplate.opsForValue().get(key);
        return attempts != null && Integer.parseInt(attempts) >= MAX_ATTEMPTS;
    }
}
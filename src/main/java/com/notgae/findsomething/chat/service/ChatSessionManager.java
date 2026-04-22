package com.notgae.findsomething.chat.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatSessionManager {

    private final StringRedisTemplate redisTemplate;

    // Redis 키 조합용 Prefix
    private static final String ROOM_SESSIONS_KEY = "chat:room:";
    private static final String SESSION_MAPPING_KEY = "chat:session:";

    // 유저 입장 (SUBSCRIBE)
    public void userEnter(String roomId, String sessionId, Long userId) {
        // 1. 해당 방(roomId)에 유저(userId) 추가 (Set 자료구조 사용 중복 방지)
        redisTemplate.opsForSet().add(ROOM_SESSIONS_KEY + roomId, String.valueOf(userId));

        // 2. 세션 끊길 때를 대비해 sessionId -> "roomId:userId" 형태로 매핑 저장
        redisTemplate.opsForValue().set(SESSION_MAPPING_KEY + sessionId, roomId + ":" + userId);
    }

    // 유저 퇴장 (DISCONNECT)
    public void userLeave(String sessionId) {
        // 세션 ID로 어느 방에 있던 어떤 유저인지 찾기
        String mapping = redisTemplate.opsForValue().get(SESSION_MAPPING_KEY + sessionId);

        if (mapping != null) {
            String[] parts = mapping.split(":");
            String roomId = parts[0];
            String userId = parts[1];

            // 해당 방에서 유저 삭제
            redisTemplate.opsForSet().remove(ROOM_SESSIONS_KEY + roomId, userId);

            // 사용이 끝난 세션 매핑 정보 삭제
            redisTemplate.delete(SESSION_MAPPING_KEY + sessionId);
        }
    }

    // 특정 유저가 현재 해당 방에 접속 중인지 확인
    public boolean isUserInRoom(String roomId, Long userId) {
        return Boolean.TRUE.equals(
                redisTemplate.opsForSet().isMember(ROOM_SESSIONS_KEY + roomId, String.valueOf(userId))
        );
    }
}
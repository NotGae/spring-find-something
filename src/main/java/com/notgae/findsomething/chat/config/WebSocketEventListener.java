package com.notgae.findsomething.chat.config;

import com.notgae.findsomething.member.dtos.MemberDetails;
import org.springframework.security.core.Authentication;
import com.notgae.findsomething.chat.service.ChatSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.security.Principal;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final ChatSessionManager chatSessionManager;

    // 클라이언트가 채팅방을 구독(입장)했을 때
    @EventListener
    public void handleSessionSubscribeEvent(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = accessor.getDestination();
        Principal user = accessor.getUser();

        if (destination != null && destination.startsWith("/sub/chats/") && user != null) {
            String roomId = destination.substring("/sub/chats/".length());

            Authentication authentication = (Authentication) user;
            MemberDetails memberDetails = (MemberDetails) authentication.getPrincipal();
            Long userId = memberDetails.getId();

            String sessionId = accessor.getSessionId();

            // Redis 출석부에 기록
            chatSessionManager.userEnter(roomId, sessionId, userId);
            log.info("채팅방 입장 기록 (Redis) - roomId: {}, userId: {}", roomId, userId);
        }
    }

    // 클라이언트가 연결을 끊었을 때 (채팅방 나감 / 앱 종료)
    @EventListener
    public void handleSessionDisconnectEvent(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        // 웹소켓이 끊어질 때는 간혹 user 정보가 휘발되는 경우가 있어서 sessionId로 지우는 것이 가장 안전합니다.
        chatSessionManager.userLeave(sessionId);
        log.info("채팅방 퇴장 기록 (Redis) - sessionId: {}", sessionId);
    }
}
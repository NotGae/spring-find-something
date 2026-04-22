package com.notgae.findsomething.chat.config;

import com.notgae.findsomething.auth.jwt.JwtProvider;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StompHandler implements ChannelInterceptor {

    private final JwtProvider jwtProvider;
    private final ChatRoomRepository chatRoomRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        // 1. 클라이언트가 웹소켓 연결(CONNECT)을 요청할 때
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // 2. STOMP 헤더에서 Authorization 토큰을 추출합니다.
            String authorizationHeader = accessor.getFirstNativeHeader("Authorization");

            if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
                String token = authorizationHeader.substring(7);

                // 3. 토큰 유효성 검증
                if (jwtProvider.validateToken(token)) {
                    Authentication authentication = jwtProvider.getAuthentication(token);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    // STOMP 세션 속성에도 사용자 이름을 저장해둘 수 있습니다.
                    accessor.setUser(authentication);
                    log.info("웹소켓 연결 성공: {}", authentication.getName());
                } else {
                    log.error("웹소켓 연결 실패: 유효하지 않은 JWT 토큰");
                    throw new IllegalArgumentException("유효하지 않은 토큰입니다.");
                }
            } else {
                log.error("웹소켓 연결 실패: Authorization 헤더가 없습니다.");
                throw new IllegalArgumentException("인증 정보가 없습니다.");
            }
        }
        else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination(); // 예: /sub/chats/7dd9...

            if (destination != null && destination.startsWith("/sub/chats/")) {
                String roomId = destination.substring("/sub/chats/".length());
                Authentication authentication = (Authentication) accessor.getUser();

                if (authentication == null) {
                    throw new IllegalArgumentException("인증 정보가 없습니다.");
                }

                MemberDetails memberDetails = (MemberDetails) authentication.getPrincipal();
                Long currentUserId = memberDetails.getId();
                // 💡 성능을 위해 DB를 찌르거나 Redis에서 권한을 확인해야 합니다.
                // chatRoomRepository.existsByIdAndParticipantId(roomId, currentUserId) 같은 쿼리 필요
                if (!chatRoomRepository.isParticipant(roomId, currentUserId)) {
                    log.warn("권한 없는 사용자의 채팅방 구독 시도 - userId: {}, roomId: {}", currentUserId, roomId);
                    throw new IllegalArgumentException("이 채팅방을 구독할 권한이 없습니다.");
                }
            }
        }
        return message;
    }
}
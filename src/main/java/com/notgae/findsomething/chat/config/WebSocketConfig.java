package com.notgae.findsomething.chat.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker // STOMP 메시지 브로커 활성화
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final StompHandler stompHandler;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 클라이언트가 웹소켓 서버에 연결하는 엔드포인트입니다.
        // 예: wss://domain.com/ws-stomp
        registry.addEndpoint("/ws-stomp")
                .setAllowedOriginPatterns("*"); // CORS 설정 (실제 운영에서는 프론트 도메인으로 제한)
        // .withSockJS(); // 프론트엔드에서 SockJS를 사용한다면 주석을 해제하세요.
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 1. 메시지 구독(수신) 요청의 prefix (프론트가 Subscribe 할 경로)
        // 예: /sub/chat/room/{chatId}
        registry.enableSimpleBroker("/sub");

        // 2. 메시지 발행(송신) 요청의 prefix (프론트가 Publish 할 경로)
        // 예: /pub/chat/message
        registry.setApplicationDestinationPrefixes("/pub");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        // 우리가 만든 JWT 인터셉터를 등록하여, 요청이 브로커로 가기 전에 토큰을 검사하게 합니다.
        registration.interceptors(stompHandler);
    }
}
package com.notgae.findsomething.chat.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "채팅 메시지 전송 요청")
@Builder
public record ChatMessageRequest(
        @Schema(description = "채팅방 ID", example = "664f0f0a1a2b3c4d5e6f7890")
        String chatRoomId,
        @Schema(description = "메시지 내용", example = "안녕하세요. 아직 찾고 계신가요?")
        String content,
        @Schema(description = "이미지 URL", example = "https://cdn.example.com/chat.png")
        String imageUrl
) {}

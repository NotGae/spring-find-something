package com.notgae.findsomething.chat.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDateTime;

@Schema(description = "채팅 메시지 전송 응답")
@Builder
public record ChatMessageResponse(
        @Schema(description = "저장된 메시지 ID", example = "665000001a2b3c4d5e6f7890")
        String messageId,
        @Schema(description = "메시지 저장 시각", example = "2026-07-10T12:30:00")
        LocalDateTime timestamp
) {
    public static ChatMessageResponse of(String messageId, LocalDateTime timestamp) {
        return ChatMessageResponse.builder()
                .messageId(messageId)
                .timestamp(timestamp)
                .build();
    }
}

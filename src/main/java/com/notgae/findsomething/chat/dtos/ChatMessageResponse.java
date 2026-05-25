package com.notgae.findsomething.chat.dtos;

import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record ChatMessageResponse(
        String messageId,
        LocalDateTime timestamp
) {
    public static ChatMessageResponse of(String messageId, LocalDateTime timestamp) {
        return ChatMessageResponse.builder()
                .messageId(messageId)
                .timestamp(timestamp)
                .build();
    }
}
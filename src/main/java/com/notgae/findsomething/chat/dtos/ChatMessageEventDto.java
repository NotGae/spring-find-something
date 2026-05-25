package com.notgae.findsomething.chat.dtos;

import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record ChatMessageEventDto(
        String chatRoomId,
        Long senderId,
        String content,
        String imageUrl,
        LocalDateTime timestamp,
        String tempMessageId
) {
    public static ChatMessageEventDto of(
            String chatRoomId,
            Long senderId,
            String content,
            String imageUrl,
            LocalDateTime now,
            String tempMessageId
    ) {
        return ChatMessageEventDto.builder()
                .chatRoomId(chatRoomId)
                .senderId(senderId)
                .content(content)
                .imageUrl(imageUrl)
                .timestamp(now)
                .tempMessageId(tempMessageId)
                .build();
    }
}
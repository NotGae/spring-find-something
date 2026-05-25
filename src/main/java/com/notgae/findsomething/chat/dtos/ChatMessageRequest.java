package com.notgae.findsomething.chat.dtos;

import lombok.Builder;

@Builder
public record ChatMessageRequest(
        String chatRoomId,
        String content,
        String imageUrl
) {}

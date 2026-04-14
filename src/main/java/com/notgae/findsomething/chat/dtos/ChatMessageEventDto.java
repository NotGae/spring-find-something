package com.notgae.findsomething.chat.dtos;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ChatMessageEventDto {
    private String chatRoomId;
    private Long senderId;
    private String content;
    private String imageUrl;
    private LocalDateTime timestamp;
    private String tempMessageId;
}
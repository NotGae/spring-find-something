package com.notgae.findsomething.chat.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
//@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@AllArgsConstructor
public class ChatRoomResponse {
    private String id;
    private String markerName;
    private String markerImage;
    private String otherUserName;
    private String lastMessage;
    private LocalDateTime lastMessageTime;
    private Long unreadCount;
}

package com.notgae.findsomething.chat.dtos;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ChatDetailResponse {
    private ChatInfo chatInfo;
    private List<MessageResponse> messages;
    private boolean hasNext;

    @Getter
    @Builder
    @AllArgsConstructor
    public static class ChatInfo {
        private String markerName;
        private String markerImage;
        private String otherUserName;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class MessageResponse {
        private String id;
        private Long senderId;
        private String senderName;
        private String content;
        private String imageUrl;
        private java.time.LocalDateTime timestamp;
    }
}

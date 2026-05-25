package com.notgae.findsomething.chat.dtos;


import com.notgae.findsomething.chat.entity.ChatMessage;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Builder
public record ChatDetailResponse(
        ChatInfo chatInfo,
        List<MessageResponse> messages,
        boolean hasNext
) {
    public static ChatDetailResponse of(ChatInfo chatInfo, List<MessageResponse> messages, boolean hasNext) {
        return ChatDetailResponse.builder()
                .chatInfo(chatInfo)
                .messages(messages)
                .hasNext(hasNext)
                .build();
    }

    @Builder
    public record ChatInfo(
            String markerName,
            String markerImage,
            String otherUserName
    ) {
        public static ChatInfo of(String markerName, String markerImage, String otherUserDisplayName) {
            return ChatInfo.builder()
                    .markerName(markerName)
                    .markerImage(markerImage)
                    .otherUserName(otherUserDisplayName)
                    .build();
        }
    }

    @Builder
    public record MessageResponse(
            String id,
            Long senderId,
            String senderName,
            String content,
            String imageUrl,
            LocalDateTime timestamp
    ) {
        public static MessageResponse of(String id, Long senderId, String senderName, String content, String imageUrl, LocalDateTime timestamp) {
            return MessageResponse.builder()
                    .id(id)
                    .senderId(senderId)
                    .senderName(senderName)
                    .content(content)
                    .imageUrl(imageUrl)
                    .timestamp(timestamp)
                    .build();
        }
        public static MessageResponse from(ChatMessage msg) {
            return MessageResponse.builder()
                    .id(msg.getId())
                    .senderId(msg.getSender().getId())
                    .senderName(msg.getSender().getDisplayName())
                    .content(msg.getContent())
                    .imageUrl(msg.getImageUrl())
                    .timestamp(msg.getCreatedAt())
                    .build();
        }
    }
}

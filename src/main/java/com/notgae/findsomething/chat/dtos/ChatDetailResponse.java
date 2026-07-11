package com.notgae.findsomething.chat.dtos;


import com.notgae.findsomething.chat.entity.ChatMessage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "채팅방 상세 응답")
@Builder
public record ChatDetailResponse(
        @Schema(description = "채팅방 요약 정보")
        ChatInfo chatInfo,
        @Schema(description = "메시지 목록")
        List<MessageResponse> messages,
        @Schema(description = "다음 페이지 존재 여부", example = "true")
        boolean hasNext
) {
    public static ChatDetailResponse of(ChatInfo chatInfo, List<MessageResponse> messages, boolean hasNext) {
        return ChatDetailResponse.builder()
                .chatInfo(chatInfo)
                .messages(messages)
                .hasNext(hasNext)
                .build();
    }

    @Schema(description = "채팅방 요약 정보")
    @Builder
    public record ChatInfo(
            @Schema(description = "마커 물품명", example = "검은색 지갑")
            String markerName,
            @Schema(description = "마커 대표 이미지 URL", example = "https://cdn.example.com/item.png")
            String markerImage,
            @Schema(description = "상대방 닉네임", example = "홍길동")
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

    @Schema(description = "채팅 메시지 응답")
    @Builder
    public record MessageResponse(
            @Schema(description = "메시지 ID", example = "665000001a2b3c4d5e6f7890")
            String id,
            @Schema(description = "발신자 ID", example = "1")
            Long senderId,
            @Schema(description = "발신자 닉네임", example = "홍길동")
            String senderName,
            @Schema(description = "메시지 내용", example = "혹시 어디에서 잃어버리셨나요?")
            String content,
            @Schema(description = "이미지 메시지 URL", example = "https://cdn.example.com/chat.png")
            String imageUrl,
            @Schema(description = "메시지 생성 시각", example = "2026-07-10T12:30:00")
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

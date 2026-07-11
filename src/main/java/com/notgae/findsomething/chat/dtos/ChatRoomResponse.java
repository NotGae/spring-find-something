package com.notgae.findsomething.chat.dtos;

import com.notgae.findsomething.chat.entity.ChatRoom;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDateTime;

@Schema(description = "채팅방 목록 응답")
@Builder
public record ChatRoomResponse(
        @Schema(description = "채팅방 ID", example = "664f0f0a1a2b3c4d5e6f7890")
        String id,
        @Schema(description = "마커 물품명", example = "검은색 지갑")
        String markerName,
        @Schema(description = "마커 대표 이미지 URL", example = "https://cdn.example.com/item.png")
        String markerImage,
        @Schema(description = "상대방 닉네임", example = "홍길동")
        String otherUserName,
        @Schema(description = "마지막 메시지", example = "안녕하세요.")
        String lastMessage,
        @Schema(description = "마지막 메시지 시각", example = "2026-07-10T12:30:00")
        LocalDateTime lastMessageTime,
        @Schema(description = "읽지 않은 메시지 수", example = "3")
        int unreadCount
) {
    public static ChatRoomResponse of(ChatRoom room, Long userId) {

        return ChatRoomResponse.builder()
                .id(room.getId())
                .markerName(room.getMarkerName())
                .markerImage(room.getMarkerFirstImage())
                .otherUserName(room.getOtherUser(userId).getDisplayName())
                .lastMessage(room.getLastMessage())
                .lastMessageTime(room.getLastMessageTime())
                .unreadCount(room.getUnreadCount(userId))
                .build();
    }
}

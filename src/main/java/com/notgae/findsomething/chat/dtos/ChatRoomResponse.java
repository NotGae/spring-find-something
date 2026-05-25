package com.notgae.findsomething.chat.dtos;

import com.notgae.findsomething.chat.entity.ChatRoom;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record ChatRoomResponse(
        String id,
        String markerName,
        String markerImage,
        String otherUserName,
        String lastMessage,
        LocalDateTime lastMessageTime,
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
                .unreadCount(room.getUnreadCount(room.getOwner().getId()))
                .build();
    }
}

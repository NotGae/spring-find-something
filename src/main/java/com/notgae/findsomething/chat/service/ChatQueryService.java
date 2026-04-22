package com.notgae.findsomething.chat.service;

import com.notgae.findsomething.chat.dtos.ChatDetailResponse;
import com.notgae.findsomething.chat.dtos.ChatRoomResponse;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.member.Member;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatQueryService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;

    @Transactional
    public ChatDetailResponse getChatDetail(String chatRoomId, Long currentUserId) {

        log.info("[Query] chatRoomRepository.findChatRoomDetailById 호출 - chatRoomId: {}", chatRoomId);
        ChatRoom room = chatRoomRepository.findChatRoomDetailById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        Member otherUser = room.getOwner().getId().equals(currentUserId) ? room.getInquirer() : room.getOwner();

        String markerImage = (room.getMarker().getImages() != null && !room.getMarker().getImages().isEmpty())
                ? room.getMarker().getImages().get(0)
                : null;

        ChatDetailResponse.ChatInfo chatInfo = ChatDetailResponse.ChatInfo.builder()
                .markerName(room.getMarker().getName())
                .markerImage(markerImage)
                .otherUserName(otherUser.getDisplayName())
                .build();

        log.info("[Query] chatMessageRepository.findByChatRoom_IdOrderByCreatedAtAsc 호출 - chatRoomId: {}", chatRoomId);
        List<ChatMessage> messageEntities = chatMessageRepository.findByChatRoomRawIdOrderByCreatedAtAsc(chatRoomId);

        List<ChatDetailResponse.MessageResponse> messageResponses = messageEntities.stream()
                .map(msg -> ChatDetailResponse.MessageResponse.builder()
                        .id(msg.getId())
                        .senderId(msg.getSender().getId())
                        .senderName(msg.getSender().getDisplayName())
                        .content(msg.getContent())
                        .imageUrl(msg.getImageUrl())
                        .timestamp(msg.getCreatedAt())
                        .build())
                .toList();

        room.resetUnreadCount(currentUserId);

        return ChatDetailResponse.builder()
                .chatInfo(chatInfo)
                .messages(messageResponses)
                .build();
    }

    public List<ChatRoomResponse> getMyChatRooms(Long userId) {

        log.info("[Query] chatRoomRepository.findMyChatRooms 호출 - userId: {}", userId);
        List<ChatRoom> chatRooms = chatRoomRepository.findChatRoomsByUserId(userId);

        return chatRooms.stream().map(room -> {
            String imageUrl = null;
            if (room.getMarker().getImages() != null && !room.getMarker().getImages().isEmpty()) {
                imageUrl = room.getMarker().getImages().get(0);
            }

            boolean isOwner = room.getOwner().getId().equals(userId);
            String otherUserName = isOwner ? room.getInquirer().getDisplayName() : room.getOwner().getDisplayName();
            long unreadCount = isOwner ? room.getOwnerUnreadCount() : room.getInquirerUnreadCount();

            return new ChatRoomResponse(
                    room.getId(),
                    room.getMarker().getName(),
                    imageUrl,
                    otherUserName,
                    room.getLastMessage(),
                    room.getLastMessageTime(),
                    unreadCount
            );
        }).toList();
    }
}
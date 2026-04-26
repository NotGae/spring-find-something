package com.notgae.findsomething.chat.service;

import com.notgae.findsomething.chat.dtos.ChatDetailResponse;
import com.notgae.findsomething.chat.dtos.ChatRoomResponse;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.member.Member;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static java.util.Collections.reverse;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatQueryService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;

    @Transactional
    public ChatDetailResponse getChatDetail(String chatRoomId, Long currentUserId) {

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

        List<ChatMessage> messageEntities = chatMessageRepository.findTop51ByChatRoomRawIdOrderByCreatedAtDesc(chatRoomId);
        boolean hasNext = messageEntities.size() > 50;

        List<ChatMessage> content = hasNext ? messageEntities.subList(0, 50) : messageEntities;
        List<ChatMessage> mutableMessages = new ArrayList<>(content);
        reverse(mutableMessages);

        List<ChatDetailResponse.MessageResponse> messageResponses = mutableMessages.stream()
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
                .hasNext(hasNext)
                .build();
    }

    @Transactional
    public SliceResponse<ChatDetailResponse.MessageResponse> getPastMessages(String chatRoomId, LocalDateTime cursor) {
        log.info("[Query] 과거 메시지 무한 스크롤 호출 - chatRoomId: {}, cursor: {}", chatRoomId, cursor);

        final int pageSize = 50;

        // 1. 요청한 사이즈(50)보다 하나 더(51) 가져옵니다.
        List<ChatMessage> messageEntities = chatMessageRepository
                .findTop51ByChatRoomRawIdAndCreatedAtLessThanOrderByCreatedAtDesc(chatRoomId, cursor);

        // 2. 다음 페이지가 있는지 확인합니다. (가져온 개수가 50보다 크면 true)
        boolean hasNext = messageEntities.size() > pageSize;

        // 3. 실제 프론트에 보낼 리스트는 50개로 잘라냅니다.
        List<ChatMessage> content = hasNext ? messageEntities.subList(0, pageSize) : messageEntities;

        // 4. 화면 표시를 위해 오름차순으로 뒤집기
        List<ChatMessage> mutableMessages = new ArrayList<>(content);
        reverse(mutableMessages);

        // 5. DTO 변환
        List<ChatDetailResponse.MessageResponse> messageResponses = mutableMessages.stream()
                .map(msg -> ChatDetailResponse.MessageResponse.builder()
                        .id(msg.getId())
                        .senderId(msg.getSender().getId())
                        .senderName(msg.getSender().getDisplayName())
                        .content(msg.getContent())
                        .imageUrl(msg.getImageUrl())
                        .timestamp(msg.getCreatedAt())
                        .build())
                .toList();

        // 6. 최종 SliceResponse 객체로 감싸서 반환
        return new SliceResponse<>(messageResponses, hasNext);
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
package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final MarkerRepository markerRepository;
    private final MemberRepository memberRepository;

    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public String createChatRoom(ChatRoomRequest request, Long currentUserId) {

        UserMarker targetMarker = (UserMarker) markerRepository.findById(request.getMarkerId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 분실물입니다."));

        if (!targetMarker.getUser().getId().equals(request.getUserId())) {
            throw new IllegalArgumentException("잘못된 요청입니다. (물건 주인 정보가 일치하지 않습니다.)");
        }

        if (currentUserId.equals(targetMarker.getUser().getId())) {
            throw new IllegalArgumentException("자신이 등록한 물건에는 채팅할 수 없습니다.");
        }

        Optional<ChatRoom> existingRoom = chatRoomRepository.findByMarkerIdAndInquirerId(request.getMarkerId(), currentUserId);
        if (existingRoom.isPresent()) {
            return existingRoom.get().getId();
        }

        Member ownerMember = targetMarker.getUser();
        Member inquirerMember = memberRepository.getReferenceById(currentUserId);

        ChatRoom newRoom = ChatRoom.builder()
                .marker(targetMarker)
                .owner(ownerMember)
                .inquirer(inquirerMember)
                .build();

        ChatRoom savedRoom = chatRoomRepository.save(newRoom);

        return savedRoom.getId();
    }

    public ChatDetailResponse getChatDetail(String chatRoomId, Long currentUserId) {
        // Implementation for getting chat details and messages
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        room.resetUnreadCount(currentUserId);

        Member otherUser;
        if (room.getOwner().getId().equals(currentUserId)) {
            otherUser = room.getInquirer();
        } else {
            otherUser = room.getOwner();
        }

        ChatDetailResponse.ChatInfo chatInfo = ChatDetailResponse.ChatInfo.builder()
                .markerName(room.getMarker().getName())
                 .markerImage(room.getMarker().getImages().get(0)) // 마커에 이미지가 있다면 이렇게 매핑
                .otherUserName(otherUser.getDisplayName())
                .build();

        List<ChatMessage> messageEntities = chatMessageRepository.findByChatRoomIdOrderByCreatedAtAsc(chatRoomId);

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

        return ChatDetailResponse.builder()
                .chatInfo(chatInfo)
                .messages(messageResponses)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ChatRoomResponse> getMyChatRooms(Long userId) {
        // Implementation for listing user's chat rooms
        List<ChatRoom> chatRooms = chatRoomRepository.findMyChatRooms(userId);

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

    @Transactional
    public ChatMessageResponse sendMessage(String chatRoomId, Long senderId, ChatMessageRequest request) {
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        Member sender = memberRepository.getReferenceById(senderId);
        String content = request.getContent();
        String imageUrl = request.getImageUrl();

        // 1. 메시지 저장
        ChatMessage message = ChatMessage.builder()
                .chatRoom(room)
                .sender(sender)
                .content(content)
                .imageUrl(imageUrl)
                .build();
        ChatMessage savedMessage = chatMessageRepository.save(message);

        // 2. 채팅방의 마지막 메시지 정보 및 안읽음 카운트 업데이트
        // (이미지일 경우 "사진을 보냈습니다." 등으로 처리)
        String displayMessage = (content == null || content.isEmpty()) && imageUrl != null
                ? "(사진)" : content;

        room.updateLastMessage(displayMessage, LocalDateTime.now(), senderId);
        // JPA 더티 체킹으로 인해 별도로 chatRoomRepository.save(room)을 호출하지 않아도 UPDATE 쿼리가 나갑니다.

        ChatDetailResponse.MessageResponse wsMessage = ChatDetailResponse.MessageResponse.builder()
                .id(message.getId())
                .senderId(sender.getId())
                .senderName(sender.getDisplayName())
                .content(message.getContent())
                .imageUrl(message.getImageUrl())
                .timestamp(message.getCreatedAt())
                .build();
        messagingTemplate.convertAndSend("/sub/chats/" + chatRoomId, wsMessage);

        ChatMessageResponse messageResponse = ChatMessageResponse.builder()
                .messageId(savedMessage.getId())
                .timestamp(savedMessage.getCreatedAt())
                .build();

        return messageResponse;
    }
}

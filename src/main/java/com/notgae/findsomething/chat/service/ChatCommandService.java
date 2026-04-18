package com.notgae.findsomething.chat.service;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ChatCommandService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final MarkerRepository markerRepository;
    private final MemberRepository memberRepository;
    private final SimpMessagingTemplate messagingTemplate;

    private final KafkaTemplate<String, Object> kafkaTemplate;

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

        return chatRoomRepository.save(newRoom).getId();
    }

    public ChatMessageResponse sendMessage(String chatRoomId, Long senderId, ChatMessageRequest request) {
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        Member sender = memberRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("유저정보가 없습니다."));
        String content = request.getContent();
        String imageUrl = request.getImageUrl();
        LocalDateTime now = LocalDateTime.now();

        String tempMessageId = UUID.randomUUID().toString();

        ChatMessageEventDto eventDto = ChatMessageEventDto.builder()
                .chatRoomId(chatRoomId)
                .senderId(senderId)
                .content(content)
                .imageUrl(imageUrl)
                .timestamp(now)
                .tempMessageId(tempMessageId)
                .build();

        kafkaTemplate.send("chat-message-topic", eventDto);

        ChatDetailResponse.MessageResponse wsMessage = ChatDetailResponse.MessageResponse.builder()
                .id(tempMessageId)
                .senderId(sender.getId())
                .senderName(sender.getDisplayName())
                .content(content)
                .imageUrl(imageUrl)
                .timestamp(now)
                .build();

        messagingTemplate.convertAndSend("/sub/chats/" + chatRoomId, wsMessage);

        return ChatMessageResponse.builder()
                .messageId(tempMessageId)
                .timestamp(now)
                .build();
    }

    public void resetUnreadCount(String chatRoomId, Long currentUserId) {
        log.info("[Query] chatRoomRepository.findById 호출 - chatRoomId: {}", chatRoomId);
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        if (!room.getOwner().getId().equals(currentUserId) && !room.getInquirer().getId().equals(currentUserId)) {
            throw new IllegalArgumentException("해당 채팅방에 접근할 권한이 없습니다.");
        }
        room.resetUnreadCount(currentUserId);
    }
}
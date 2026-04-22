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
        var markerEntity = markerRepository.findById(request.getMarkerId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 분실물입니다."));

        if (!(markerEntity instanceof UserMarker targetMarker)) {
            throw new IllegalArgumentException("유저가 등록한 분실물에만 채팅을 걸 수 있습니다.");
        }

        // 아래 로직은 기존과 동일하게 유지!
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

    public ChatMessageResponse sendMessage(Long senderId, String senderDisplayName, ChatMessageRequest request) {
        String chatRoomId = request.getChatRoomId();
        Member sender = memberRepository.getReferenceById(senderId);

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

        kafkaTemplate.send("chat-message-topic", chatRoomId, eventDto);
        ChatDetailResponse.MessageResponse wsMessage = ChatDetailResponse.MessageResponse.builder()
                .id(tempMessageId)
                .senderId(sender.getId())
                .senderName(senderDisplayName)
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
}
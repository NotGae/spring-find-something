package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.ChatMessageEventDto;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.chat.service.ChatSessionManager;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatKafkaConsumer {

    private final ChatMessageRepository chatMessageRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final MemberRepository memberRepository;

    private final ChatSessionManager chatSessionManager;

    @Transactional
    @KafkaListener(topics = "chat-message-topic", groupId = "chat-group")
    public void consumeChatMessage(ChatMessageEventDto event) {
        try {
            ChatRoom room = chatRoomRepository.getReferenceById(event.getChatRoomId());
            Member sender = memberRepository.getReferenceById(event.getSenderId());

//            if (room != null && sender != null) {
                // 1. 메시지 DB 저장
            ChatMessage message = ChatMessage.builder()
                    .chatRoom(room)
                    .sender(sender)
                    .content(event.getContent())
                    .imageUrl(event.getImageUrl())
                    .build();
            chatMessageRepository.save(message);

            Long otherUserId = room.getOwner().getId().equals(sender.getId())
                    ? room.getInquirer().getId()
                    : room.getOwner().getId();

            boolean isOtherUserPresent = chatSessionManager.isUserInRoom(room.getId(), otherUserId);

            // 2. 채팅방 갱신
            String displayMessage = (event.getContent() == null || event.getContent().isEmpty()) && event.getImageUrl() != null
                    ? "(사진)" : event.getContent();
            room.updateLastMessage(displayMessage, event.getTimestamp(), sender.getId(), isOtherUserPresent);

            log.info("채팅 비동기 DB 저장 성공: 방 ID {}", room.getId());
//            } else {
//                log.warn("채팅 비동기 저장 실패 - 방 또는 유저를 찾을 수 없음. ChatRoomId: {}, SenderId: {}",
//                        event.getChatRoomId(), event.getSenderId());
//            }
        } catch (Exception e) {
            log.error("채팅 메시지 비동기 저장 중 에러 발생", e);
        }
    }
}
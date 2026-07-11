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

import java.util.List;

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
    public void consumeChatMessages(List<ChatMessageEventDto> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        for (ChatMessageEventDto event : events) {
            try {
                ChatRoom room = chatRoomRepository.getReferenceById(event.chatRoomId());
                Member sender = memberRepository.getReferenceById(event.senderId());

                ChatMessage message = ChatMessage.of(room, sender, event.content(), event.imageUrl());
                chatMessageRepository.save(message);

                Long otherUserId = room.getOtherUser(sender.getId()).getId();
                boolean isOtherUserPresent = chatSessionManager.isUserInRoom(room.getId(), otherUserId);

                String displayMessage = (event.content() == null || event.content().isEmpty()) && event.imageUrl() != null
                        ? "(사진)" : event.content();
                room.updateLastMessage(displayMessage, event.timestamp(), sender.getId(), isOtherUserPresent);

                log.info("채팅 비동기 DB 저장 성공: 방 ID {}", room.getId());
            } catch (Exception e) {
                log.error("채팅 메시지 비동기 저장 중 에러 발생 - event: {}", event, e);
            }
        }
    }
}
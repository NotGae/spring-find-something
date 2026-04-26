package com.notgae.findsomething.chat.repository;

import com.notgae.findsomething.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, String> {
    List<ChatMessage> findTop51ByChatRoomRawIdOrderByCreatedAtDesc(String chatRoomRawId);

    List<ChatMessage> findTop51ByChatRoomRawIdAndCreatedAtLessThanOrderByCreatedAtDesc(
            String chatRoomRawId,
            LocalDateTime createdAt
    );
}
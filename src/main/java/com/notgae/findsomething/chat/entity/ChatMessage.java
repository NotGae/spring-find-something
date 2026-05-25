package com.notgae.findsomething.chat.entity;

import com.notgae.findsomething.member.Member;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Table(name = "chat_message", indexes = {
        @Index(name = "idx_chatroom_createdat", columnList = "chat_room_id, created_at DESC")
})
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // 이 메시지가 속한 채팅방
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_room_id")
    private ChatRoom chatRoom;

    @Column(name = "chat_room_id", insertable = false, updatable = false)
    private String chatRoomRawId;

    // 메시지를 보낸 사람
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id")
    private Member sender;

    @Column(columnDefinition = "TEXT")
    private String content;

    private String imageUrl;

    @CreatedDate
    private LocalDateTime createdAt;

    public static ChatMessage of(ChatRoom chatRoom, Member sender, String content, String imageUrl) {
        return ChatMessage.builder()
                .chatRoom(chatRoom)
                .sender(sender)
                .content(content)
                .imageUrl(imageUrl)
                .build();
    }
}
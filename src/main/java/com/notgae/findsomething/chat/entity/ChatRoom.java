package com.notgae.findsomething.chat.entity;

import com.notgae.findsomething.marker.entity.UserMarker; // 분실물 엔티티 (실제 이름에 맞게 수정)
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
public class ChatRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    // 어떤 분실물에 대한 채팅방인지
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marker_id")
    private UserMarker marker;

    // 아이템 등록자 (주인)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private Member owner;

    // 대화를 건 사람 (문의자)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inquirer_id")
    private Member inquirer;

    private String lastMessage;

    private LocalDateTime lastMessageTime;

    @Builder.Default
    private int ownerUnreadCount = 0;

    @Builder.Default
    private int inquirerUnreadCount = 0;

    @CreatedDate
    private LocalDateTime createdAt;

    public void updateLastMessage(String message, LocalDateTime time, Long senderId, boolean isOtherUserPresent) {
        this.lastMessage = message;
        this.lastMessageTime = time;

        // 보낸 사람이 주인이면 문의자의 안읽음 카운트 증가, 반대면 주인의 카운트 증가
        if (!isOtherUserPresent) {
            if (this.owner.getId().equals(senderId)) {
                this.inquirerUnreadCount++;
            } else {
                this.ownerUnreadCount++;
            }
        }
    }

    public void resetUnreadCount(Long userId) {
        if (this.owner.getId().equals(userId)) {
            this.ownerUnreadCount = 0;
        } else {
            this.inquirerUnreadCount = 0;
        }
    }
}
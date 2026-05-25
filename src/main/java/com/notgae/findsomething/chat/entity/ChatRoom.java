package com.notgae.findsomething.chat.entity;

import com.notgae.findsomething.marker.entity.UserMarker;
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

    public static ChatRoom of(UserMarker targetMarker, Member ownerMember, Member inquirerMember) {
        return ChatRoom.builder()
                .marker(targetMarker)
                .owner(ownerMember)
                .inquirer(inquirerMember)
                .build();
    }

    public void updateLastMessage(String message, LocalDateTime time, Long senderId, boolean isOtherUserPresent) {
        this.lastMessage = message;
        this.lastMessageTime = time;

        // 보낸 사람이 주인이면 문의자의 안읽음 카운트 증가, 반대면 주인의 카운트 증가
        if (!isOtherUserPresent) {
            if (isOwner(senderId)) {
                this.inquirerUnreadCount++;
            } else {
                this.ownerUnreadCount++;
            }
        }
    }

    public int getUnreadCount(Long currentUserId) {
        if (isOwner(currentUserId)) {
            return this.ownerUnreadCount;
        }
        return this.inquirerUnreadCount;
    }

    public void resetUnreadCount(Long userId) {
        if (this.owner.getId().equals(userId)) {
            this.ownerUnreadCount = 0;
        } else {
            this.inquirerUnreadCount = 0;
        }
    }

    public Member getOtherUser(Long currentUserId) {
        if (isOwner(currentUserId)) {
            return this.inquirer;
        }
        return this.owner;
    }

    public boolean isOwner(Long currentUserId) {
        return this.owner.getId().equals(currentUserId);
    }
    public String getMarkerName() {
        return this.marker.getName();
    }
    public String getMarkerFirstImage() {
        return this.getMarker().getFirstImage();
    }
}
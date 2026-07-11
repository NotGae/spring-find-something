package com.notgae.findsomething.member;

import com.notgae.findsomething.role.Role;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String email;

    @Column(unique = true, nullable = false)
    private String displayName;

    private String provider;
    private String providerId;

    private String picture;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(255) default 'ACTIVE'")
    private MemberStatus status = MemberStatus.ACTIVE;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;

    @CreatedDate
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    private boolean enabled = true;

    @Builder
    public Member(String email, String displayName, String password, String picture, String provider, String providerId, MemberStatus status, Role role) {
        this.email = email;
        this.displayName = displayName;
        this.password = password;
        this.picture = picture;
        this.provider = provider;
        this.providerId = providerId;
        this.role = role;
        this.status = status == null ? MemberStatus.ACTIVE : status;
    }

    public static Member of(String email, String name, String hashedPassword, Role role) {
        return Member.builder()
                .email(email)
                .displayName(name)
                .password(hashedPassword)
                .role(role)
                .build();
    }

    public void updateDisplayName(String displayName) {
        this.displayName = displayName;
    }
    public void updatePassword(String password) {
        this.password = password;
    }

    // ✅ 소셜 로그인 시 정보 업데이트 (이름이나 사진이 변경되었을 때)
    public Member update(String nickname, String picture) {
        this.displayName = nickname;
        this.picture = picture;
        return this;
    }

    public void updatePicture(String picture) {
        this.picture = picture;
    }

    public Member linkSocial(String provider, String providerId) {
        this.provider = provider;
        this.providerId = providerId;
        return this;
    }

    public void toggleEnabled() {
        this.enabled = !this.enabled;
    }

    public void changeRole(Role role) {
        this.role = role;
    }
}

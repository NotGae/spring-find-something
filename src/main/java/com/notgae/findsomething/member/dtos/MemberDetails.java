package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MemberDetails implements UserDetails, OAuth2User, Serializable {
    private static final long serialVersionUID = 1L;

    // Member 엔티티의 필드들을 직접 복사하여 저장합니다.
    private Long id;
    private String email;
    private String password;
    private String displayName;
    private String role; // List<String>으로 변경
    private String provider;
    private String picture;
    private boolean enabled;
    private Map<String, Object> attributes; // OAuth2 속성

    // Member 엔티티를 받아서 필요한 정보만 MemberDetails의 필드에 복사합니다.
    public MemberDetails(Member member) {
        this.id = member.getId();
        this.email = member.getEmail();
        this.provider = member.getProvider();
        this.picture = member.getPicture();
        this.password = member.getPassword();
        this.displayName = member.getDisplayName();
        this.role = member.getRole().name();
        this.enabled = member.isEnabled();
    }

    // 2. OAuth2 로그인용 생성자
    public MemberDetails(Member member, Map<String, Object> attributes) {
        // 위 생성자 로직 재사용
        this(member);
        this.attributes = attributes;
    }

    public static MemberDetails from(Member member) {
        return MemberDetails.builder()
                .id(member.getId())
                .email(member.getEmail())
                .displayName(member.getDisplayName())
                .provider(member.getProvider())
                .picture(member.getPicture())
                .password(member.getPassword())
                .role(member.getRole().name())
                .enabled(member.isEnabled())
                .build();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // roles 리스트의 각 문자열을 SimpleGrantedAuthority 객체로 변환하여 반환
        if (role == null || role.isEmpty()) {
            return Collections.emptyList();
        }
        return List.of(new SimpleGrantedAuthority(this.role));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() { return email; }
    public String getRole() { return role; }
    public Long getId() {
        return id;
    }
    public String getDisplayName() {
        return displayName;
    }
    public String getEmail() { return email; }
    public String getProvider() { return provider; }
    public String getPicture() { return picture; }
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public String getName() { return email; }
}
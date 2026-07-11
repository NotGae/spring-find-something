package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "회원 정보 응답")
@Builder
public record MemberResponseDto(
        @Schema(description = "회원 ID", example = "1")
        Long id,
        @Schema(description = "이메일", example = "user@example.com")
        String email,
        @Schema(description = "닉네임", example = "홍길동")
        String displayName,
        @Schema(description = "프로필 이미지 URL", example = "https://cdn.example.com/profile.png")
        String profileImage,
        @Schema(description = "로그인 provider", example = "LOCAL")
        String provider,
        @Schema(description = "사용자 권한", example = "ROLE_USER")
        String role
) {
    public static MemberResponseDto from(MemberDetails auth) {
        return MemberResponseDto.builder()
                .id(auth.getId())
                .email(auth.getEmail())
                .role(auth.getRole())
                .displayName(auth.getDisplayName())
                .profileImage(auth.getPicture())
                .provider(auth.getProvider())
                .build();
    }
    public static MemberResponseDto from(Member auth) {
        return MemberResponseDto.builder()
                .id(auth.getId())
                .email(auth.getEmail())
                .role(auth.getRole().name())
                .displayName(auth.getDisplayName())
                .profileImage(auth.getPicture())
                .provider(auth.getProvider())
                .build();
    }
}

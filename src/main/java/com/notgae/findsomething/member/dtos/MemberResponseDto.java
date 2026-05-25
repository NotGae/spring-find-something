package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import lombok.Builder;

@Builder
public record MemberResponseDto(
        Long id,
        String email,
        String displayName,
        String profileImage,
        String provider,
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
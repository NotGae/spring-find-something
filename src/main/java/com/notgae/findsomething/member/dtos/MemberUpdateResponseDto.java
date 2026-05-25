package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import lombok.Builder;

@Builder
public record MemberUpdateResponseDto(
        Long id,
        String displayName,
        String profileImage,
        String token
) {
    public static MemberUpdateResponseDto of(Member member, String newToken) {
        return MemberUpdateResponseDto.builder()
                .id(member.getId())
                .displayName(member.getDisplayName())
                .profileImage(member.getPicture())
                .token(newToken)
                .build();
    }

}
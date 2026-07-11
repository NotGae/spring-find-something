package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "회원 정보 수정 응답")
@Builder
public record MemberUpdateResponseDto(
        @Schema(description = "회원 ID", example = "1")
        Long id,
        @Schema(description = "변경된 닉네임", example = "새닉네임")
        String displayName,
        @Schema(description = "변경된 프로필 이미지 URL", example = "https://cdn.example.com/profile.png")
        String profileImage,
        @Schema(description = "변경된 사용자 정보가 반영된 새 Access Token", example = "eyJhbGciOiJIUzI1NiJ9...")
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

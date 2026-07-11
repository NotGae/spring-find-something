package com.notgae.findsomething.member.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "회원 정보 수정 요청")
@Builder
public record MemberUpdateRequestDto(
        @Schema(description = "변경할 닉네임", example = "새닉네임")
        String displayName,
        @Schema(description = "변경할 프로필 이미지 URL", example = "https://cdn.example.com/profile.png")
        String profileImage
) {}

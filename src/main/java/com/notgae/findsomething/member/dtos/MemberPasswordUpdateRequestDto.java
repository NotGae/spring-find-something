package com.notgae.findsomething.member.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "비밀번호 변경 요청")
@Builder
public record MemberPasswordUpdateRequestDto(
        @Schema(description = "현재 비밀번호", example = "oldPassword123!")
        String currentPassword,
        @Schema(description = "새 비밀번호", example = "newPassword123!")
        String newPassword
) {}

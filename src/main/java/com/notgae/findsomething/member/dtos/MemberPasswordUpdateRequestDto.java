package com.notgae.findsomething.member.dtos;

import lombok.Builder;

@Builder
public record MemberPasswordUpdateRequestDto(
        String currentPassword,
        String newPassword
) {}

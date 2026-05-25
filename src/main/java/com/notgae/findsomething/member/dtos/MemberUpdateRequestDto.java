package com.notgae.findsomething.member.dtos;

import lombok.Builder;

@Builder
public record MemberUpdateRequestDto(
        String displayName,
        String profileImage
) {}
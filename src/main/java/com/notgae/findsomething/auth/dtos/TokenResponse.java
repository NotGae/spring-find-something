package com.notgae.findsomething.auth.dtos;

import lombok.Builder;


@Builder
public record TokenResponse(
        String token,
        UserInfo user,
        String refreshToken,
        String grantType,
        Long accessTokenExpiresIn
) {
    @Builder
    public record UserInfo(
            Long id,
            String name,
            String email
    ) {
    }
}
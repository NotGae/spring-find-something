package com.notgae.findsomething.auth.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class TokenResponse {

    private String token;
    private UserInfo user;

    private String refreshToken;
    private String grantType; // "Bearer"
    private Long accessTokenExpiresIn;

    @Getter
    @Builder
    @AllArgsConstructor
    public static class UserInfo {
        private Long id;
        private String name;
        private String email;
    }
}
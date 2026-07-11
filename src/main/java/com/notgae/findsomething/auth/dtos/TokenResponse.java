package com.notgae.findsomething.auth.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "JWT 발급 응답")
@Builder
public record TokenResponse(
        @Schema(description = "Access Token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,

        @Schema(description = "로그인 사용자 정보")
        UserInfo user,

        @Schema(description = "Refresh Token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String refreshToken,

        @Schema(description = "토큰 타입", example = "Bearer")
        String grantType,

        @Schema(description = "Access Token 만료까지 남은 시간(ms)", example = "3600000")
        Long accessTokenExpiresIn
) {
    @Schema(description = "토큰 응답에 포함되는 사용자 요약 정보")
    @Builder
    public record UserInfo(
            @Schema(description = "사용자 ID", example = "1")
            Long id,
            @Schema(description = "사용자 닉네임", example = "홍길동")
            String name,
            @Schema(description = "사용자 이메일", example = "user@example.com")
            String email
    ) {
    }
}

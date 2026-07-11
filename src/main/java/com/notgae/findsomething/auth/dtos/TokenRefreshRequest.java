package com.notgae.findsomething.auth.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT 재발급 요청")
public record TokenRefreshRequest(
        @Schema(description = "재발급에 사용할 Refresh Token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String refreshToken
) {}

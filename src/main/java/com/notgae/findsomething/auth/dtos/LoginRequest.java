package com.notgae.findsomething.auth.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Schema(description = "일반 로그인 요청")
@Builder
public record LoginRequest(
        @Schema(description = "사용자 이메일", example = "user@example.com")
        @NotBlank(message = "이메일을 입력해주세요.")
        String email,

        @Schema(description = "사용자 비밀번호", example = "password123!")
        @NotBlank(message = "비밀번호를 입력해주세요.")
        @Size(max = 50, message = "비밀번호가 너무 깁니다.")
        String password
) {

        public static LoginRequest of(String email, String password) {
                return LoginRequest.builder()
                        .email(email)
                        .password(password)
                        .build();
        }

}

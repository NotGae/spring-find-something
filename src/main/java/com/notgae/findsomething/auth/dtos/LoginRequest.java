package com.notgae.findsomething.auth.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;


@Builder
public record LoginRequest(
        @NotBlank(message = "이메일을 입력해주세요.")
        String email,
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
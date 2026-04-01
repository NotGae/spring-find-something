package com.notgae.findsomething.member.dtos;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RegisterForm {
    // 프론트엔드의 "name" -> 백엔드의 "displayName" 역할
    @NotBlank(message = "이름(닉네임)은 필수입니다")
    @Pattern(regexp = "^[가-힣a-zA-Z0-9]{2,16}$", message = "이름은 특수문자 없이 2~16자여야 합니다")
    private String name;

    // 프론트엔드의 "email" -> 백엔드의 "email" 겸 "username(로그인 아이디)" 역할
    @NotBlank(message = "이메일은 필수입니다")
    @Email(message = "올바른 이메일 형식이 아닙니다")
    private String email;

    @NotBlank(message = "비밀번호는 필수입니다")
    @Pattern(regexp = "^[a-zA-Z0-9!@#$%^&*]{8,20}$", message = "비밀번호는 영문/숫자/특수문자 포함 8~20자여야 합니다")
    private String password;
}

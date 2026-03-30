package com.notgae.findsomething.member.dtos;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RegisterForm {
    @NotBlank(message = "아이디는 필수입니다")
    @Pattern(regexp = "^[a-zA-Z0-9]{8,20}$", message = "아이디는 영문/숫자 8~20자여야 합니다")
    private String username;

    @NotBlank(message = "닉네임은 필수입니다")
    @Pattern(regexp = "^[가-힣a-zA-Z0-9]{2,16}$", message = "닉네임은 특수문자 없이 2~16자여야 합니다")
    private String displayName;

    @NotBlank(message = "비밀번호는 필수입니다")
    @Pattern(regexp = "^[a-zA-Z0-9!@#$%^&*]{8,20}$", message = "비밀번호는 영문/숫자 8~20자여야 합니다")
    private String password;
}

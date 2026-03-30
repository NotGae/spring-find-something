package com.notgae.findsomething.config.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class CustomAuthFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {

        String errorMessage;

        // 1. 발생한 예외에 따라 표시할 에러 메시지 분기 처리
        if (exception instanceof BadCredentialsException) {
            errorMessage = "아이디 또는 비밀번호가 맞지 않습니다. 다시 확인해 주세요.";
        } else if (exception instanceof LockedException) {
            // 우리가 만든 Redis 계정 잠금 예외 메시지 ("비밀번호를 5회 이상 틀렸습니다...")
            errorMessage = exception.getMessage();
        } else if (exception instanceof UsernameNotFoundException) {
            errorMessage = "계정이 존재하지 않습니다. 회원가입 진행 후 로그인 해주세요.";
        } else {
            errorMessage = "알 수 없는 이유로 로그인에 실패하였습니다. 관리자에게 문의하세요.";
        }

        // 2. 메시지를 URL 파라미터로 안전하게 넘기기 위해 인코딩 (한글 깨짐 방지)
        errorMessage = URLEncoder.encode(errorMessage, StandardCharsets.UTF_8);

        // 3. /login 페이지로 리다이렉트 하면서 error 파라미터와 메시지(exception)를 달아줍니다.
        setDefaultFailureUrl("/login?error=true&exception=" + errorMessage);

        // 4. 부모 클래스의 메서드 실행 (실제 리다이렉트 동작)
        super.onAuthenticationFailure(request, response, exception);
    }
}
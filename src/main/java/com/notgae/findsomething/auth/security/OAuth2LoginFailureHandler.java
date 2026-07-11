package com.notgae.findsomething.auth.security;

import jakarta.servlet.ServletException;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Component
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    @Value("${frontend.redirect-base-url:http://localhost:3000}")
    private String frontendRedirectBaseUrl;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) throws IOException, ServletException {
        // 로그인 실패 시 프론트엔드의 로그인 페이지로 리다이렉트하며 에러 파라미터 전달
        String targetUrl = UriComponentsBuilder.fromUriString(frontendRedirectBaseUrl.replaceAll("/$", "") + "/login")
                .queryParam("error", "소셜 로그인에 실패했습니다.")
                .build().toUriString();

        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
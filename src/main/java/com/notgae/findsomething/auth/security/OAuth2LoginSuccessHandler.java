package com.notgae.findsomething.auth.security;

import com.notgae.findsomething.auth.jwt.JwtProvider;
import com.notgae.findsomething.member.dtos.MemberDetails;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtProvider jwtProvider;
    private final StringRedisTemplate redisTemplate;

    @Value("${frontend.redirect-base-url:http://localhost:3000}")
    private String frontendRedirectBaseUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {

        // 1. JWT 토큰 생성
        String accessToken = jwtProvider.createAccessToken(authentication);
        String refreshToken = jwtProvider.createRefreshToken(authentication);

        // 2. Redis에 Refresh Token 저장
        redisTemplate.opsForValue().set(
                "RT:" + authentication.getName(),
                refreshToken,
                jwtProvider.getRefreshTokenValidityTime(),
                TimeUnit.MILLISECONDS
        );

        // 3. 유저 정보 추출
        MemberDetails memberDetails = (MemberDetails) authentication.getPrincipal();

        // 4. 프론트엔드로 리다이렉트할 URL 조립 (프론트엔드 요구사항에 맞춰 파라미터명 변경 및 추가)
        String targetUrl = UriComponentsBuilder.fromUriString(frontendRedirectBaseUrl.replaceAll("/$", "") + "/oauth-success")
                .queryParam("token", accessToken) // accessToken -> token으로 통일
                .queryParam("refreshToken", refreshToken)
                .queryParam("id", memberDetails.getId())
                // 한글 닉네임이 깨지지 않도록 URL 인코딩
                .queryParam("name", URLEncoder.encode(memberDetails.getDisplayName(), StandardCharsets.UTF_8))
                .queryParam("email", memberDetails.getUsername())
                .build().toUriString();

        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
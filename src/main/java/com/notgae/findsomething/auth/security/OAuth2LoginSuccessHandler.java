package com.notgae.findsomething.auth.security;

import com.notgae.findsomething.auth.jwt.JwtProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtProvider jwtProvider;
    private final RedisTemplate<String, String> redisTemplate;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {

        // 1. 인증 정보(OAuth2 로그인 유저)를 바탕으로 JWT 토큰 생성
        String accessToken = jwtProvider.createAccessToken(authentication);
        String refreshToken = jwtProvider.createRefreshToken(authentication);

        // 2. Refresh Token을 Redis에 저장
        redisTemplate.opsForValue().set(
                "RT:" + authentication.getName(),
                refreshToken,
                jwtProvider.getRefreshTokenValidityTime(),
                TimeUnit.MILLISECONDS
        );

        // 3. 프론트엔드(React)의 특정 페이지로 토큰을 담아서 리다이렉트
        // React 쪽에 라우팅이 설정되어 있어야 합니다. (예: /oauth-success)
        String targetUrl = UriComponentsBuilder.fromUriString("http://localhost:3000/oauth-success")
                .queryParam("accessToken", accessToken)
                .queryParam("refreshToken", refreshToken)
                .build().toUriString();

        // 4. 프론트엔드로 리다이렉트
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
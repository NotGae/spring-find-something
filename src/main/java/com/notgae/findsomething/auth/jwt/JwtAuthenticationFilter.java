package com.notgae.findsomething.auth.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 클라이언트의 모든 요청을 가로채 JWT 토큰이 유효한지 검사하는 필터.
 * OncePerRequestFilter를 상속받아 요청당 한 번만 실행되도록 보장합니다.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;
    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        // 1. Request Header에서 JWT 토큰을 추출합니다.
        String jwt = resolveToken(request);

        // 2. resolveToken을 통해 토큰을 받아온 후, validateToken으로 토큰 유효성을 검사합니다.
        //    토큰이 유효하다면, Authentication 객체를 받아와서 SecurityContext에 저장합니다.
        if (StringUtils.hasText(jwt) && jwtProvider.validateToken(jwt)) {
            String isLogout = redisTemplate.opsForValue().get("BL:" + jwt);

            if (ObjectUtils.isEmpty(isLogout)) {
                Authentication authentication = jwtProvider.getAuthentication(jwt);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                logger.warn("로그아웃된 토큰으로의 접근 시도입니다.");
            }
        }

        // 다음 필터로 요청을 전달합니다.
        filterChain.doFilter(request, response);
    }

    // Request Header에서 토큰 정보를 추출하는 메서드
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            // "Bearer " 접두사를 제거하고 실제 토큰 값만 반환합니다.
            return bearerToken.substring(7);
        }
        return null;
    }
}
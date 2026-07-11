package com.notgae.findsomething.config.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("!load-test")
public class GlobalRateLimitFilter extends OncePerRequestFilter {

    // IP별 버킷을 저장할 캐시맵
    private final Map<String, Bucket> authCache = new ConcurrentHashMap<>();
    private final Map<String, Bucket> mapCache = new ConcurrentHashMap<>();
    private final Map<String, Bucket> defaultCache = new ConcurrentHashMap<>();

    // 1. 인증(로그인/회원가입) 제어: 1초에 2번 허용 (무차별 대입 방어)
    private Bucket createAuthBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(2)
                .refillGreedy(2, Duration.ofSeconds(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    // 2. 지도 마커 조회 제어: 1초에 10번 허용 (유저가 지도를 빠르게 드래그하는 상황 감안)
    private Bucket createMapBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(10)
                .refillGreedy(10, Duration.ofSeconds(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }
    // 🌟 2. 글로벌 기본 버킷: 일반 유저는 절대 1초에 50번을 누를 수 없음 (DoS 공격 방어용)
    private Bucket createDefaultBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(50)
                .refillGreedy(50, Duration.ofSeconds(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();
        String ip = getClientIP(request);

        // --- 1. 인증 속도 제한 ---
        if (uri.startsWith("/api/auth/")) {
            Bucket bucket = authCache.computeIfAbsent(ip, k -> createAuthBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "인증 요청이 너무 많습니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }
        // --- 2. 지도 영역 마커 조회 속도 제한 ---
        else if (uri.equals("/api/markers") && request.getMethod().equalsIgnoreCase("GET")) {
            Bucket bucket = mapCache.computeIfAbsent(ip, k -> createMapBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "지도 이동이 너무 빠릅니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }
        // --- 🌟 3. 그 외 모든 요청에 대한 기본 방어막 (Catch-All) ---
        else {
            Bucket bucket = defaultCache.computeIfAbsent(ip, k -> createDefaultBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "비정상적인 트래픽이 감지되었습니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429 에러 코드
        response.setContentType("text/json;charset=UTF-8");
        String json = String.format("{\"code\": \"COMMON-429\", \"message\": \"%s\"}", message);

        response.getWriter().write(json);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();

        return request.getMethod().equalsIgnoreCase("OPTIONS")
                || uri.startsWith("/swagger-ui/")
                || uri.startsWith("/v3/api-docs/")
                || uri.equals("/favicon.ico");
    }

    private String getClientIP(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");

        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");

        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp.trim();
        }

        return request.getRemoteAddr();
    }
}
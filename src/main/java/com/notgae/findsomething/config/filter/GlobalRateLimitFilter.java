package com.notgae.findsomething.config.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GlobalRateLimitFilter extends OncePerRequestFilter {

    // IP별 버킷을 저장할 캐시맵
    private final Map<String, Bucket> authCache = new ConcurrentHashMap<>();
    private final Map<String, Bucket> mapCache = new ConcurrentHashMap<>();
    private final Map<String, Bucket> externalApiCache = new ConcurrentHashMap<>();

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

    // 3. 경찰청 외부 API 제어: 1초에 3번 허용 (경찰청 서버로부터 차단당하는 것 방지)
    private Bucket createExternalApiBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(3)
                .refillGreedy(3, Duration.ofSeconds(1))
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

        // --- 2. 지도 영역 마커 조회 속도 제한 (DB ST_Within 쿼리 보호) ---
        if (uri.equals("/api/markers") && request.getMethod().equalsIgnoreCase("GET")) {
            Bucket bucket = mapCache.computeIfAbsent(ip, k -> createMapBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "지도 이동이 너무 빠릅니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }

        // --- 3. 경찰청 외부 데이터 조회 속도 제한 ---
        // 예: /api/markers/{markerId}/police-items 같은 URL을 쓴다고 가정
        // /police/{markerId}/items
        if (uri.contains("/police") && uri.contains("/items")) {
            Bucket bucket = externalApiCache.computeIfAbsent(ip, k -> createExternalApiBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "경찰청 데이터 조회 요청이 너무 많습니다. 천천히 클릭해주세요.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429 에러 코드
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }

    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0];
    }
}
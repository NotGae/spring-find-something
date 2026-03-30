package com.notgae.findsomething.config.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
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

    private final Map<String, Bucket> loginCache = new ConcurrentHashMap<>();
    private final Map<String, Bucket> searchCache = new ConcurrentHashMap<>(); // 검색용 버킷
    private final Map<String, Bucket> paymentCache = new ConcurrentHashMap<>(); // 결제용 버킷

    // 1. 로그인 제어: 1초에 2번 허용
    private Bucket createLoginBucket() {
        Refill refill = Refill.greedy(2, Duration.ofSeconds(1));
        return Bucket.builder().addLimit(Bandwidth.classic(2, refill)).build();
    }

    // 2. 검색 제어: 1초에 5번 허용 (유저의 자연스러운 타이핑/클릭 감안)
    private Bucket createSearchBucket() {
        Refill refill = Refill.greedy(5, Duration.ofSeconds(1));
        return Bucket.builder().addLimit(Bandwidth.classic(5, refill)).build();
    }

    // 3. 결제 제어: 1초에 1번 허용 (결제 버튼 연타, PG사 API 어뷰징 방지)
    private Bucket createPaymentBucket() {
        Refill refill = Refill.greedy(1, Duration.ofSeconds(1));
        return Bucket.builder().addLimit(Bandwidth.classic(1, refill)).build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();
        String method = request.getMethod();
        String ip = getClientIP(request);

        // --- 1. 로그인 속도 제한 ---
        boolean isFormLogin = uri.equals("/login") && method.equalsIgnoreCase("POST");
        boolean isOAuthLogin = uri.startsWith("/oauth2/authorization/") && method.equalsIgnoreCase("GET");
        if (isFormLogin || isOAuthLogin) {
            Bucket bucket = loginCache.computeIfAbsent(ip, k -> createLoginBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "로그인 시도가 너무 많습니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }

        // --- 2. 검색 쿼리 속도 제한 (DB 보호) ---
        // 상품 검색("/search"), 게시물 검색("/post/list"), 상품 목록 검색("/products/list")에 keyword 파라미터가 있는 경우
        boolean isSearch = (uri.equals("/search") || uri.equals("/post/list") || uri.equals("/products/list"))
                && request.getParameter("keyword") != null;

        if (isSearch) {
            Bucket bucket = searchCache.computeIfAbsent(ip, k -> createSearchBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "검색 요청이 너무 많습니다. 잠시 후 다시 시도해주세요.");
                return;
            }
        }

        // --- 3. 결제 승인 속도 제한 (PG사 API 보호) ---
        boolean isPaymentConfirm = uri.equals("/confirm") && method.equalsIgnoreCase("POST");
        if (isPaymentConfirm) {
            Bucket bucket = paymentCache.computeIfAbsent(ip, k -> createPaymentBucket());
            if (!bucket.tryConsume(1)) {
                sendErrorResponse(response, "결제 처리 중입니다. 잠시만 기다려주세요.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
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
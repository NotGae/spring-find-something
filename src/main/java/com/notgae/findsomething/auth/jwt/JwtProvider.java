package com.notgae.findsomething.auth.jwt;

import com.notgae.findsomething.member.dtos.MemberDetails;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.stream.Collectors;

@Slf4j
@Component
public class JwtProvider {

    private final SecretKey key;
    @Getter
    private final long accessTokenValidityTime;
    @Getter
    private final long refreshTokenValidityTime;

    public JwtProvider(@Value("${jwt.secret}") String secretKey,
                       @Value("${jwt.access-token-validity-in-milliseconds}") long accessTokenValidityTime,
                       @Value("${jwt.refresh-token-validity-in-milliseconds}") long refreshTokenValidityTime) {
        this.key = createSecretKey(secretKey);
        this.accessTokenValidityTime = accessTokenValidityTime;
        this.refreshTokenValidityTime = refreshTokenValidityTime;
    }

    private SecretKey createSecretKey(String secretKey) {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secretKey);
        } catch (IllegalArgumentException e) {
            keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        }

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes for HS256.");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String createRefreshToken(Authentication authentication) {
        long now = (new Date()).getTime();
        Date validity = new Date(now + this.refreshTokenValidityTime);

        return Jwts.builder()
                .subject(authentication.getName()) // Access Token과 달리 별다른 claim 없이 만료 시간만 길게 설정
                .expiration(validity)
                .signWith(key)
                .compact();
    }

    // 1. JWT 토큰 생성 (로그인 성공 시 호출됨)
    public String createAccessToken(Authentication authentication) {
        String authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));

        MemberDetails memberDetails = (MemberDetails) authentication.getPrincipal();

        long now = (new Date()).getTime();
        Date validity = new Date(now + this.accessTokenValidityTime);

        return Jwts.builder()
                .subject(memberDetails.getUsername())
                .claim("auth", authorities)
                .claim("id", memberDetails.getId())
                .claim("email", memberDetails.getEmail())
                .claim("displayName", memberDetails.getDisplayName())
                .claim("provider", memberDetails.getProvider())
                .claim("picture", memberDetails.getPicture())
                .expiration(validity)
                .signWith(key)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    // 2. JWT 토큰에서 인증 정보(Authentication) 가져오기
    public Authentication getAuthentication(String accessToken) {
        Claims claims = parseClaims(accessToken);

        if (claims.get("auth") == null) {
            throw new RuntimeException("권한 정보가 없는 토큰입니다.");
        }

        Collection<? extends GrantedAuthority> authorities =
                Arrays.stream(claims.get("auth").toString().split(","))
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());

        // JWT에 들어있는 숫자 타입은 안전하게 파싱하기 위해 String 변환 후 Long으로 만듭니다.
        Long id = claims.get("id") != null ? Long.valueOf(claims.get("id").toString()) : null;

        // 🚀 핵심: DB를 거치지 않고 직접 MemberDetails를 생성하여 SecurityContext에 밀어넣음!
        MemberDetails principal = MemberDetails.builder()
                .id(id)
                .email(claims.get("email", String.class))
                .displayName(claims.get("displayName", String.class))
                .provider(claims.get("provider", String.class))
                .picture(claims.get("picture", String.class))
                .password("") // 비밀번호는 어차피 인증 필터 지났으므로 불필요
                .role(claims.get("auth").toString())
                .enabled(true)
                .build();

        return new UsernamePasswordAuthenticationToken(principal, accessToken, authorities);
    }

    // 3. 토큰의 유효성 검증
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (io.jsonwebtoken.security.SecurityException | MalformedJwtException e) {
            log.debug("잘못된 JWT 서명입니다.");
        } catch (ExpiredJwtException e) {
            log.debug("만료된 JWT 토큰입니다.");
        } catch (UnsupportedJwtException e) {
            log.debug("지원되지 않는 JWT 토큰입니다.");
        } catch (IllegalArgumentException e) {
            log.debug("JWT 토큰이 잘못되었습니다.");
        }
        return false;
    }

    // 토큰 파싱 (만료된 토큰이어도 정보를 꺼내기 위해)
    private Claims parseClaims(String accessToken) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(accessToken).getPayload();
        } catch (ExpiredJwtException e) {
            return e.getClaims();
        }
    }

    public Long getExpiration(String accessToken) {
        // accessToken 남은 유효시간
        Date expiration = Jwts.parser().verifyWith(key).build().parseSignedClaims(accessToken).getPayload().getExpiration();
        // 현재 시간
        Long now = new Date().getTime();
        return (expiration.getTime() - now);
    }
}
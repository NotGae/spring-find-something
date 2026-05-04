package com.notgae.findsomething.auth.services;

import com.notgae.findsomething.auth.dtos.LoginRequest;
import com.notgae.findsomething.auth.dtos.TokenRefreshRequest;
import com.notgae.findsomething.auth.dtos.TokenResponse;
import com.notgae.findsomething.auth.jwt.JwtProvider;
import com.notgae.findsomething.member.dtos.MemberDetails;
import com.notgae.findsomething.member.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManagerBuilder authenticationManagerBuilder;
    private final JwtProvider jwtProvider;
    private final StringRedisTemplate redisTemplate;
    private final CustomUserDetailsService customUserDetailsService;

    @Transactional
    public TokenResponse login(LoginRequest loginRequest) {
        // 1. Login ID/PW 를 기반으로 AuthenticationToken 생성
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword());

        // 2. 실제 검증 (사용자 비밀번호 체크) 이 이루어지는 부분
        //    authenticate 메서드가 실행될 때 CustomUserDetailsService 에서 만든 loadUserByUsername 메서드가 실행됨
        Authentication authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);

        MemberDetails memberDetails = (MemberDetails) authentication.getPrincipal();

        // 3. 인증 정보를 기반으로 JWT 토큰 생성
        String accessToken = jwtProvider.createAccessToken(authentication);
        String refreshToken = jwtProvider.createRefreshToken(authentication);

        // 4. RefreshToken을 Redis에 저장 (만료 시간과 함께)
        redisTemplate.opsForValue().set(
                "RT:" + authentication.getName(), // Key: "RT:user@email.com"
                refreshToken,
                jwtProvider.getRefreshTokenValidityTime(),
                TimeUnit.MILLISECONDS
        );

        // 5. 토큰 DTO에 담아 반환
        return TokenResponse.builder()
                .grantType("Bearer")
                .token(accessToken) // accessToken -> token으로 변경
                .refreshToken(refreshToken)
                .accessTokenExpiresIn(jwtProvider.getAccessTokenValidityTime())
                .user(TokenResponse.UserInfo.builder() // 유저 정보 세팅
                        .id(memberDetails.getId())
                        .name(memberDetails.getDisplayName())
                        .email(memberDetails.getUsername()) // email을 username으로 사용했으므로
                        .build())
                .build();
    }

    @Transactional
    public TokenResponse reissue(TokenRefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        // 1. Refresh Token 검증
        if (!jwtProvider.validateToken(refreshToken)) {
            throw new IllegalArgumentException("Refresh Token이 유효하지 않거나 만료되었습니다. 다시 로그인해주세요.");
        }

        // 2. 토큰에서 유저 이름(username) 가져오기
        String username = jwtProvider.getUsernameFromToken(refreshToken);

        // 3. Redis에서 저장된 Refresh Token 가져오기
        String storedRefreshToken = redisTemplate.opsForValue().get("RT:" + username);

        // 4. Redis에 토큰이 없거나, 보낸 토큰과 일치하지 않으면 에러
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new IllegalArgumentException("변조된 Refresh Token 이거나 이미 로그아웃된 사용자입니다.");
        }

        // 5. 유저 정보 다시 불러오기 (권한 정보를 세팅하기 위해)
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(username);

        MemberDetails memberDetails = (MemberDetails) userDetails;

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        // 6. 새로운 토큰 생성
        String newAccessToken = jwtProvider.createAccessToken(authentication);
        String newRefreshToken = jwtProvider.createRefreshToken(authentication);

        // 7. Redis의 Refresh Token 업데이트
        redisTemplate.opsForValue().set(
                "RT:" + username,
                newRefreshToken,
                jwtProvider.getRefreshTokenValidityTime(),
                TimeUnit.MILLISECONDS
        );

        // 8. 새 토큰 반환
        return TokenResponse.builder()
                .grantType("Bearer")
                .token(newAccessToken) // accessToken -> token으로 변경
                .refreshToken(newRefreshToken)
                .accessTokenExpiresIn(jwtProvider.getAccessTokenValidityTime())
                .user(TokenResponse.UserInfo.builder() // 유저 정보 세팅
                        .id(memberDetails.getId())
                        .name(memberDetails.getDisplayName())
                        .email(memberDetails.getUsername())
                        .build())
                .build();
    }

    public void logout(String accessToken, String username) {
        // 1. Redis에서 해당 유저의 Refresh Token 삭제
        if (redisTemplate.opsForValue().get("RT:" + username) != null) {
            redisTemplate.delete("RT:" + username);
        }

        // 2. Access Token 유효시간 가지고 와서 BlackList로 저장
        Long expiration = jwtProvider.getExpiration(accessToken);
        if (expiration > 0) {
            redisTemplate.opsForValue().set(
                    "BL:" + accessToken, // Prefix로 BL(BlackList) 지정
                    "logout",
                    expiration,
                    TimeUnit.MILLISECONDS
            );
        }
    }
}
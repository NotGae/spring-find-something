package com.notgae.findsomething.auth.controllers;

import com.notgae.findsomething.auth.dtos.LoginRequest;
import com.notgae.findsomething.auth.dtos.TokenRefreshRequest;
import com.notgae.findsomething.auth.dtos.TokenResponse;
import com.notgae.findsomething.auth.services.AuthService;
import com.notgae.findsomething.member.dtos.RegisterForm;
import com.notgae.findsomething.member.service.MemberCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@Tag(name = "Auth", description = "회원가입, 일반 로그인, OAuth2 로그인, JWT 재발급 API")
@RestController
@RequestMapping("api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final MemberCommandService memberCommandService;

    @Operation(summary = "일반 로그인", description = "이메일과 비밀번호로 로그인하고 Access Token과 Refresh Token을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "요청 값 검증 실패", content = @Content),
            @ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호 불일치", content = @Content)
    })
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest loginRequest) {

        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @Operation(summary = "회원가입", description = "신규 회원을 생성한 뒤 자동 로그인 처리하여 JWT 토큰을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "회원가입 및 로그인 성공",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "요청 값 검증 실패 또는 중복 회원", content = @Content)
    })
    @PostMapping("/register")
    public ResponseEntity<TokenResponse> register(@Valid @RequestBody RegisterForm form) {
        memberCommandService.saveMember(form);

        LoginRequest loginRequest = LoginRequest.of(form.email(), form.password());

        TokenResponse tokenResponse = authService.login(loginRequest);

        return ResponseEntity.ok(tokenResponse);
    }

    @Operation(summary = "OAuth2 로그인 시작", description = "provider 경로 값에 따라 Spring Security OAuth2 인증 엔드포인트로 리다이렉트합니다. 예: google")
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "OAuth2 인증 URL로 리다이렉트")
    })
    @GetMapping("/oauth/{provider}")
    public void oauthLogin(
            @Parameter(description = "OAuth2 provider 이름", example = "google") @PathVariable String provider,
            @Parameter(hidden = true) HttpServletResponse response) throws IOException {
        response.sendRedirect("/oauth2/authorization/" + provider);
    }

    @Operation(summary = "JWT 재발급", description = "Refresh Token을 검증하고 새로운 Access Token과 Refresh Token을 재발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "토큰 재발급 성공",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh Token 만료 또는 유효하지 않음", content = @Content)
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(authService.reissue(request));
    }
}

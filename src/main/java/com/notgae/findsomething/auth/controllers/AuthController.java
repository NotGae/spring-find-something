package com.notgae.findsomething.auth.controllers;

import com.notgae.findsomething.auth.dtos.LoginRequest;
import com.notgae.findsomething.auth.dtos.TokenRefreshRequest;
import com.notgae.findsomething.auth.dtos.TokenResponse;
import com.notgae.findsomething.auth.services.AuthService;
import com.notgae.findsomething.member.dtos.RegisterForm;
import com.notgae.findsomething.member.service.MemberCommandService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final MemberCommandService memberCommandService;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest loginRequest) {

        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @PostMapping("/register")
    public ResponseEntity<TokenResponse> register(@Valid @RequestBody RegisterForm form) {
        memberCommandService.saveMember(form);

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(form.getEmail());
        loginRequest.setPassword(form.getPassword());

        TokenResponse tokenResponse = authService.login(loginRequest);

        return ResponseEntity.ok(tokenResponse);
    }

    @GetMapping("/oauth/{provider}")
    public void oauthLogin(@PathVariable String provider, HttpServletResponse response) throws IOException {
        response.sendRedirect("/oauth2/authorization/" + provider);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(authService.reissue(request));
    }
}
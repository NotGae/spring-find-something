package com.notgae.findsomething.config;

import com.notgae.findsomething.config.filter.GlobalRateLimitFilter;
import com.notgae.findsomething.config.security.CustomAuthFailureHandler;
import com.notgae.findsomething.member.service.CustomOAuth2UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;
    private final GlobalRateLimitFilter loginRateLimitFilter;
    private final CustomAuthFailureHandler customAuthFailureHandler;
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, RoleHierarchy roleHierarchy) throws Exception {
        http.csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/webhooks/**")
        );
        http.addFilterBefore(loginRateLimitFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterBefore(loginRateLimitFilter, OAuth2AuthorizationRequestRedirectFilter.class);
        http.authorizeHttpRequests((authorize) ->
                authorize
                        // 1. 누구나 접근 가능한 경로
                        .requestMatchers(
                                "/", "/login", "/register",
                                "/products/**",
                                "/post/list", "/post/view/**", "/api/posts/**",
                                "/api/reviews",
                                "/search",
                                "/css/**", "/js/**", "/images/**", "/error",
                                "/swagger-ui/**", "/v3/api-docs/**",
                                "/success", "/fail",
                                "/api/webhooks/delivery"
                        ).permitAll()

                        // ⭐ 2. 관리자(ADMIN)만 접근 가능한 경로 추가 (URL 방어)
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // 3. 그 외 나머지 요청은 로그인한 사용자만 접근 가능
                        .anyRequest().authenticated()
        );

        // 소셜 로그인 설정
        http.oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                .userInfoEndpoint(userInfo -> userInfo
                        .userService(customOAuth2UserService)
                )
        );

        // 일반 로그인 설정
        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/")
                // ⭐ 실패 시 우리가 만든 핸들러가 작동하도록 설정! (이 줄 추가)
                .failureHandler(customAuthFailureHandler)
                .permitAll()
        );

        // 로그아웃 설정
        http.logout( logout -> logout.logoutUrl("/logout") );

        return http.build();
    }
}
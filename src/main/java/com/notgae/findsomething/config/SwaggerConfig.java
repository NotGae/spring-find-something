package com.notgae.findsomething.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    public static final String JWT_SCHEME_NAME = "JWT";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(apiInfo())
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local Development Server"),
                        new Server()
                                .url("https://findlostitem.xyz")
                                .description("Production Server")
                ))
                .components(new Components()
                        .addSecuritySchemes(JWT_SCHEME_NAME, jwtSecurityScheme())
                );
    }

    private Info apiInfo() {
        return new Info()
                .title("Find Something API")
                .description("""
                        위치 기반 분실물 등록, 조회, 채팅, 경찰청 유실물 데이터 연동을 제공하는 백엔드 API 문서입니다.

                        주요 기능:
                        - 이메일/비밀번호 기반 JWT 인증
                        - Google OAuth2 로그인
                        - Kakao Map 기반 위치 정보 조회
                        - 분실물/습득물 마커 등록 및 조회
                        - WebSocket/STOMP 기반 실시간 채팅
                        - 경찰청 유실물 데이터 동기화
                        - S3 Presigned URL 기반 이미지 업로드
                        """)
                .version("1.0.0")
                .contact(new Contact()
                        .name("NotGae")
                        .url("https://github.com/NotGae/spring-find-something"));
    }

    private SecurityScheme jwtSecurityScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .name("Authorization");
    }
}

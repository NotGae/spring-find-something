package com.notgae.findsomething;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "System", description = "서버 상태 확인용 API")
@Slf4j
@RestController
@RequestMapping("/api")
public class ApiController {

    @Operation(summary = "서버 시간 조회", description = "백엔드 서버의 현재 시간을 문자열로 반환합니다.")
    @SecurityRequirement(name = "JWT")
    @ApiResponse(responseCode = "200", description = "서버 시간 조회 성공",
            content = @Content(schema = @Schema(implementation = String.class)))
    @GetMapping("/server/time")
    public String serverTime() {
        log.info("serverTime");
        return LocalDateTime.now().toString();
    }
}

package com.notgae.findsomething.dtos;

import com.notgae.findsomething.exceptions.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "공통 에러 응답")
public record ErrorResponse(
        @Schema(description = "에러 코드", example = "MEMBER_NOT_FOUND")
        String code,
        @Schema(description = "에러 메시지", example = "요청한 리소스를 찾을 수 없습니다.")
        String message,
        @Schema(description = "에러 발생 시각", example = "2026-07-10T12:30:00")
        LocalDateTime timestamp
) {
    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(
                errorCode.getCode(),
                message != null ? message : errorCode.getDefaultMessage(),
                LocalDateTime.now()
        );
    }
}

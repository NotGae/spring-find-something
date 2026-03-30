package com.notgae.findsomething.dtos;

import com.notgae.findsomething.exceptions.ErrorCode;

import java.time.LocalDateTime;

public record ErrorResponse(
        String code,
        String message,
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

package com.notgae.findsomething.exceptions;

import lombok.Getter;

@Getter
public enum ErrorCode {

    /* =======================
       COMMON
    ======================= */
    NOT_FOUND("COMMON-404", "요청한 리소스를 찾을 수 없습니다."),
    ACCESS_DENIED("COMMON-403", "접근 권한이 없습니다."),
    PERMISSION_DENIED("BUSINESS-403", "리소스에 대한 권한이 없습니다."),
    INVALID_ARGUMENT("COMMON-400", "잘못된 요청입니다."),
    TOO_MANY_REQUESTS("COMMON-429", "요청 횟수를 초과했습니다."),
    INTERNAL_ERROR("COMMON-500", "서버 내부 오류가 발생했습니다."),

    /* =======================
       AUTH / MEMBER
    ======================= */
    USERNAME_NOT_FOUND("AUTH-404", "회원을 찾을 수 없습니다."),

    /* =======================
       AWS / S3
    ======================= */
    PRESIGNED_URL_FAIL("AWS-500", "Presigned URL 발급에 실패했습니다.");

    private final String code;
    private final String defaultMessage;

    ErrorCode(String code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}

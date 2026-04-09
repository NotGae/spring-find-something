package com.notgae.findsomething.marker.enums;

import lombok.Getter;

@Getter
public enum UserMarkerStatus {
    ACTIVE("active", "진행 중"),
    RESOLVED("resolved", "찾음 완료");

    private final String value; // 프론트에서 요구하는 영문 소문자
    private final String description;

    UserMarkerStatus(String value, String description) {
        this.value = value;
        this.description = description;
    }

    public static UserMarkerStatus fromString(String statusStr) {
        if (statusStr == null || statusStr.trim().isEmpty()) {
            throw new IllegalArgumentException("상태 값이 비어있습니다.");
        }

        for (UserMarkerStatus status : UserMarkerStatus.values()) {
            // 대소문자 구분 없이 "RESOLVED" 나 "resolved" 모두 허용하도록 처리
            if (status.name().equalsIgnoreCase(statusStr) || status.getValue().equalsIgnoreCase(statusStr)) {
                return status;
            }
        }
        // 허용되지 않은 값이면 바로 예외 발생 (400 Bad Request 등 에러 핸들러로 넘김)
        throw new IllegalArgumentException("유효하지 않은 상태 값입니다: " + statusStr);
    }
}

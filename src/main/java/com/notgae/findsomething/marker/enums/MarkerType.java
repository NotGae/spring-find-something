package com.notgae.findsomething.marker.enums;

import lombok.Getter;

@Getter
public enum MarkerType {
    USER("user", "유저"),
    POLICE("police", "경찰서");

    private final String value; // 프론트에서 요구하는 영문 소문자 ("user", "police")
    private final String description;

    MarkerType(String value, String description) {
        this.value = value;
        this.description = description;
    }
}
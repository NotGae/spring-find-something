package com.notgae.findsomething.marker.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum Category {
    WALLET("지갑"),
    PHONE("핸드폰"),
    BAG("가방"),
    RING("귀중품"),
    OTHER("기타");

    private final String description;

    Category(String description) {
        this.description = description;
    }
    @JsonValue
    public String getDescription() {
        return description;
    }

    @JsonCreator
    public static Category from(String description) {
        // koreanName이 null이거나 비어있으면 null 반환 (또는 예외 처리)
        if (description == null || description.isEmpty()) {
            return null;
        }

        // Enum의 모든 값을 순회하며 koreanName이 일치하는 것을 찾음
        return Arrays.stream(Category.values())
                .filter(category -> category.getDescription().equals(description))
                .findFirst()
                // 일치하는 것이 없으면 예외 발생
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 카테고리입니다: " + description));
    }
}

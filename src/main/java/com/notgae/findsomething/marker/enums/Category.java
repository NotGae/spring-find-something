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
    public static Category from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();
        return Arrays.stream(Category.values())
                .filter(category -> category.getDescription().equals(normalized)
                        || category.name().equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 카테고리입니다: " + value));
    }
}

package com.notgae.findsomething.s3;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

@Getter
public enum ImageType {
    ITEM_IMAGE,
    ITEM_IMAGE2;

    @JsonCreator
    public static ImageType from(String value) {
        return switch (value.toUpperCase()) {
            case "IMAGE", "ITEM_IMAGE" -> ITEM_IMAGE;
            default -> throw new IllegalArgumentException("Unknown folder: " + value);
        };
    }
}

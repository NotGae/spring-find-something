package com.notgae.findsomething.s3;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

@Getter
public enum ImageType {
    ITEM_REGISTER_IMAGE,
    PROFILE_IMAGE,
    CHAT_IMAGE;

    @JsonCreator
    public static ImageType from(String value) {
        return switch (value.toUpperCase()) {
            case "IMAGE", "ITEM_REGISTER_IMAGE", "REGISTER_IMAGE" -> ITEM_REGISTER_IMAGE;
            case "PROFILE_IMAGE" -> PROFILE_IMAGE;
            case "CHAT_IMAGE" -> CHAT_IMAGE;
            default -> throw new IllegalArgumentException("Unknown folder: " + value);
        };
    }
}

package com.notgae.findsomething.role;

import lombok.Getter;

@Getter
public enum Role {
    ROLE_ADMIN("관리자"),
    ROLE_MANAGER("매니저"),
    ROLE_USER("유저");

    private final String description;

    Role(String description) {
        this.description = description;
    }
}

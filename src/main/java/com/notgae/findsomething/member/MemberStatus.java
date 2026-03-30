package com.notgae.findsomething.member;

public enum MemberStatus {
    ACTIVE("활성화"),
    BANNED("정지");

    private final String description;

    MemberStatus(String description) {
        this.description = description;
    }
}

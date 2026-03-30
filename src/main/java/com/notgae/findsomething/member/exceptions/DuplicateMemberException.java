package com.notgae.findsomething.member.exceptions;


public class DuplicateMemberException extends RuntimeException {
    public DuplicateMemberException(String field, String value) {
        super(String.format("중복된 %s: '%s' 은(는) 이미 사용 중입니다.", field, value));
    }
}

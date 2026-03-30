package com.notgae.findsomething.member.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MemberUpdateDto {
    private String displayName;
    private String currentPassword;
    private String newPassword;
}
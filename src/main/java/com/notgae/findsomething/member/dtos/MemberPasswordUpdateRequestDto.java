package com.notgae.findsomething.member.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

//{
//        "currentPassword": "oldPassword123",
//        "newPassword": "newPassword456"
//        }
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MemberPasswordUpdateRequestDto {
    private String currentPassword;
    private String newPassword;
}

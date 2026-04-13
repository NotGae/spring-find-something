package com.notgae.findsomething.member.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

//Response:
//        {
//        "id": "user_id",
//        "name": "변경된 닉네임",
//        "profileImage": "https://cdn.example.com/new_profile.jpg"
//        }
@Getter
@Builder
@AllArgsConstructor
public class MemberUpdateResponseDto {
    private Long id;
    private String displayName;
    private String profileImage;
    private String token;
}

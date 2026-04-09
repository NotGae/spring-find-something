package com.notgae.findsomething.member.dtos;

import lombok.Getter;
import lombok.Setter;

//{
//        "name": "변경된 닉네임",
//        "profileImage": "https://cdn.example.com/new_profile.jpg"
//        }
@Getter
@Setter
public class MemberUpdateRequestDto {
    private String displayName;
    private String profileImage;
}
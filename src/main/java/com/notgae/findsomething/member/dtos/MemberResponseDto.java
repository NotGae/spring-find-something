package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

//Response:
//        {
//        "id": "user_id",
//        "email": "user@example.com",
//        "name": "홍길동",
//        "profileImage": "https://cdn.example.com/profile.jpg",
//        "provider": "LOCAL" // LOCAL, KAKAO, GOOGLE 등
//        }

@Getter
@Setter
@Builder
@AllArgsConstructor
public class MemberResponseDto {
    private Long id;
    private String email;
    private String displayName;
    private String profileImage;
    private String provider;
}

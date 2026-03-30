package com.notgae.findsomething.member.dtos;

import com.notgae.findsomething.member.Member;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;
import java.util.stream.Collectors;

@Getter
@Setter
public class MemberDto {
    private Long id;
    private String username;
    private String displayName;
    private boolean enabled;
    private String role;

    public static MemberDto of(Member member) {
        MemberDto memberDto = new MemberDto();
        memberDto.id = member.getId();
        memberDto.username = member.getUsername();
        memberDto.displayName = member.getDisplayName();
        memberDto.enabled = member.isEnabled();
        memberDto.role = member.getRole().name();
        return memberDto;
    }
}

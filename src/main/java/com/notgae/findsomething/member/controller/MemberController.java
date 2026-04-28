package com.notgae.findsomething.member.controller;

import com.notgae.findsomething.member.dtos.*;
import com.notgae.findsomething.member.service.MemberCommandService;
import com.notgae.findsomething.member.service.MemberQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class MemberController {

    private final MemberQueryService memberQueryService;
    private final MemberCommandService memberCommandService;

    @GetMapping("/me")
    public ResponseEntity<MemberResponseDto> getMyInfo(@AuthenticationPrincipal MemberDetails auth) {
        MemberResponseDto responseDto = MemberResponseDto.builder()
                .id(auth.getId())
                .email(auth.getEmail())
                .role(auth.getRole())
                .displayName(auth.getDisplayName())
                .profileImage(auth.getPicture())
                .provider(auth.getProvider())
                .build();
        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/me")
    public ResponseEntity<MemberUpdateResponseDto> updateMyInfo(
            @RequestBody MemberUpdateRequestDto dto,
            @AuthenticationPrincipal MemberDetails auth) {

        MemberUpdateResponseDto responseDto = memberCommandService.updateMember(auth.getId(), dto);

        return ResponseEntity.ok(responseDto);
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal MemberDetails auth) {
        memberCommandService.deleteByMemberId(auth.getId());

        return ResponseEntity.ok().build();
    }

    @PutMapping("/password")
    public ResponseEntity<Void> updatePassword(
            @RequestBody MemberPasswordUpdateRequestDto dto,
            @AuthenticationPrincipal MemberDetails auth) {
        if (auth.getProvider() != null && !auth.getProvider().equals("LOCAL")) {
            throw new IllegalArgumentException("소셜 로그인 사용자는 비밀번호를 변경할 수 없습니다.");
        }
        memberCommandService.updatePassword(dto, auth.getId());

        return ResponseEntity.ok().build();
    }
}

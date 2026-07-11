package com.notgae.findsomething.member.controller;

import com.notgae.findsomething.member.dtos.*;
import com.notgae.findsomething.member.service.MemberCommandService;
import com.notgae.findsomething.member.service.MemberQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Members", description = "로그인 사용자 프로필 조회, 수정, 탈퇴, 비밀번호 변경 API")
@SecurityRequirement(name = "JWT")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class MemberController {

    private final MemberQueryService memberQueryService;
    private final MemberCommandService memberCommandService;

    @Operation(summary = "내 정보 조회", description = "현재 로그인한 사용자의 프로필과 권한 정보를 조회합니다.")
    @ApiResponse(responseCode = "200", description = "내 정보 조회 성공",
            content = @Content(schema = @Schema(implementation = MemberResponseDto.class)))
    @GetMapping("/me")
    public ResponseEntity<MemberResponseDto> getMyInfo(@Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {
        MemberResponseDto responseDto = MemberResponseDto.from(auth);
        return ResponseEntity.ok(responseDto);
    }

    @Operation(summary = "내 정보 수정", description = "현재 로그인한 사용자의 닉네임과 프로필 이미지를 수정하고 새 JWT를 반환합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "내 정보 수정 성공",
                    content = @Content(schema = @Schema(implementation = MemberUpdateResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "요청 값 검증 실패", content = @Content)
    })
    @PutMapping("/me")
    public ResponseEntity<MemberUpdateResponseDto> updateMyInfo(
            @RequestBody MemberUpdateRequestDto dto,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {

        MemberUpdateResponseDto responseDto = memberCommandService.updateMember(auth.getId(), dto);

        return ResponseEntity.ok(responseDto);
    }

    @Operation(summary = "회원 탈퇴", description = "현재 로그인한 사용자의 계정을 탈퇴 처리합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "회원 탈퇴 성공"),
            @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content)
    })
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {
        memberCommandService.deleteByMemberId(auth.getId());

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "비밀번호 변경", description = "LOCAL 로그인 사용자의 비밀번호를 변경합니다. 소셜 로그인 사용자는 변경할 수 없습니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "비밀번호 변경 성공"),
            @ApiResponse(responseCode = "400", description = "소셜 로그인 사용자 또는 요청 값 오류", content = @Content)
    })
    @PutMapping("/password")
    public ResponseEntity<Void> updatePassword(
            @RequestBody MemberPasswordUpdateRequestDto dto,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {
        if (auth.getProvider() != null && !auth.getProvider().equals("LOCAL")) {
            throw new IllegalArgumentException("소셜 로그인 사용자는 비밀번호를 변경할 수 없습니다.");
        }
        memberCommandService.updatePassword(dto, auth.getId());

        return ResponseEntity.ok().build();
    }
}

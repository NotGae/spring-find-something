package com.notgae.findsomething.member.service;

import com.notgae.findsomething.auth.jwt.JwtProvider;
import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.member.dtos.*;
import com.notgae.findsomething.member.exceptions.DuplicateMemberException;
import com.notgae.findsomething.role.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void saveMember(RegisterForm form) {
        String email = form.getEmail();
        String name = form.getName();
        String password = form.getPassword();

        if(memberRepository.existsByEmail(email) || memberRepository.existsByUsername(email)) {
            throw new DuplicateMemberException("이메일", email);
        }
        if(memberRepository.existsByDisplayName(name)) {
            throw new DuplicateMemberException("이름", name);
        }

        String hashedPassword = passwordEncoder.encode(password);

        Member member = Member.builder()
                .email(email)
                .username(email)
                .displayName(name)
                .password(hashedPassword)
                .role(Role.ROLE_USER)
                .build();

        memberRepository.save(member);
    }

    @Transactional
    public void deleteByMemberId(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("삭제할 계정이 없습니다."));

        memberRepository.delete(member);
    }

    @Transactional
    public void updatePassword(MemberPasswordUpdateRequestDto dto, Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("잘못된 유저값입니다."));

        if (passwordEncoder.matches(dto.getCurrentPassword(), member.getPassword())) {
            member.updatePassword(passwordEncoder.encode(dto.getNewPassword()));
        } else {
            throw new IllegalArgumentException("잘못된 비밀번호입니다.");
        }
    }

    @Transactional(readOnly = true)
    public MemberResponseDto findByMemberId(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));
        MemberResponseDto responseDto = MemberResponseDto.builder()
                .id(member.getId())
                .displayName(member.getDisplayName())
                .email(member.getEmail())
                .profileImage(member.getPicture())
                .provider(member.getProvider())
                .build();
        return responseDto;
    }
    @Transactional
    public void updateEnabledState(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));
        member.setEnabled(!member.isEnabled());
    }
    @Transactional
    public MemberUpdateResponseDto updateMember(Long memberId, MemberUpdateRequestDto dto) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));

        if (dto.getDisplayName() != null && !dto.getDisplayName().isBlank()
                && !dto.getDisplayName().equals(member.getDisplayName())) {

            if (memberRepository.existsByDisplayName(dto.getDisplayName())) {
                throw new DuplicateMemberException("닉네임", dto.getDisplayName());
            }
            member.updateDisplayName(dto.getDisplayName());
        }
        if (dto.getProfileImage() != null && !dto.getProfileImage().isBlank()) {
            member.updatePicture(dto.getProfileImage());
        }
        MemberDetails updatedUserDetails = MemberDetails.builder()
                .id(member.getId())
                .username(member.getUsername())
                .email(member.getEmail())
                .displayName(member.getDisplayName()) // 방금 바뀐 새 닉네임!
                .provider(member.getProvider())
                .picture(member.getPicture())         // 방금 바뀐 새 프사!
                .password("") // 비밀번호는 토큰에 안 들어가므로 빈 값
                .role(member.getRole().name())
                .enabled(member.isEnabled())
                .build();

        Authentication newAuth = new UsernamePasswordAuthenticationToken(
                updatedUserDetails, "",
                Collections.singletonList(new SimpleGrantedAuthority(member.getRole().name()))
        );
        String newToken = jwtProvider.createAccessToken(newAuth);

        MemberUpdateResponseDto responseDto = MemberUpdateResponseDto.builder()
                .id(memberId)
                .displayName(dto.getDisplayName())
                .profileImage(dto.getProfileImage())
                .token(newToken)
                .build();

        return responseDto;
    }
}

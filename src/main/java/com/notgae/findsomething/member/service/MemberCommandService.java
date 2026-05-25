package com.notgae.findsomething.member.service;

import com.notgae.findsomething.auth.jwt.JwtProvider;
import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.member.dtos.*;
import com.notgae.findsomething.member.exceptions.DuplicateMemberException;
import com.notgae.findsomething.role.Role;
import com.notgae.findsomething.s3.S3Service;
import com.notgae.findsomething.s3.S3TempImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional // 🌟 클래스 전체에 쓰기 트랜잭션 적용
public class MemberCommandService {

    private final MemberRepository memberRepository;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final S3Service s3Service;
    private final S3TempImageService s3TempImageService;

    public void saveMember(RegisterForm form) {
        String email = form.email();
        String name = form.name();
        String password = form.password();

        if(memberRepository.existsByEmail(email)) {
            throw new DuplicateMemberException("이메일", email);
        }
        if(memberRepository.existsByDisplayName(name)) {
            throw new DuplicateMemberException("이름", name);
        }

        String hashedPassword = passwordEncoder.encode(password);

        Member member = Member.of(email, name, hashedPassword, Role.ROLE_USER);

        memberRepository.save(member);
    }

    public void deleteByMemberId(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("삭제할 계정이 없습니다."));

        memberRepository.delete(member);
    }

    public void updatePassword(MemberPasswordUpdateRequestDto dto, Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("잘못된 유저값입니다."));

        if (passwordEncoder.matches(dto.currentPassword(), member.getPassword())) {
            member.updatePassword(passwordEncoder.encode(dto.newPassword()));
        } else {
            throw new IllegalArgumentException("잘못된 비밀번호입니다.");
        }
    }

    public void updateEnabledState(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));
        member.toggleEnabled();
    }

    public MemberUpdateResponseDto updateMember(Long memberId, MemberUpdateRequestDto dto) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));

        // 닉네임 변경 처리
        if (dto.displayName() != null && !dto.displayName().isBlank()
                && !dto.displayName().equals(member.getDisplayName())) {
            if (memberRepository.existsByDisplayName(dto.displayName())) {
                throw new DuplicateMemberException("닉네임", dto.displayName());
            }
            member.updateDisplayName(dto.displayName());
        }

        // 프로필 이미지 변경 처리
        if (dto.profileImage() != null && !dto.profileImage().isBlank()) {
            String oldPicture = member.getPicture();

            // 기존 이미지가 존재하고, S3 URL(aws.s3.product-url-prefix가 포함된 경우)이라면 삭제
            if (oldPicture != null && oldPicture.startsWith("http")) {
                try {
                    s3Service.deleteByUrl(oldPicture);
                } catch (Exception e) {
                    // S3 삭제 실패로 인해 유저 정보 업데이트가 롤백되지 않도록 로그만 남기고 진행
                    log.warn("기존 프로필 이미지 S3 삭제 실패 (URL: {}): {}", oldPicture, e.getMessage());
                }
            }

            member.updatePicture(dto.profileImage());
            s3TempImageService.markAsSaved(List.of(dto.profileImage()));
        }

        // 토큰 재발급 로직
        MemberDetails updatedUserDetails = MemberDetails.from(member);

        Authentication newAuth = new UsernamePasswordAuthenticationToken(
                updatedUserDetails, "",
                Collections.singletonList(new SimpleGrantedAuthority(member.getRole().name()))
        );
        String newToken = jwtProvider.createAccessToken(newAuth);

        return MemberUpdateResponseDto.of(member, newToken);
    }
}
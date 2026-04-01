package com.notgae.findsomething.member.service;

import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.member.dtos.MemberDto;
import com.notgae.findsomething.member.dtos.MemberUpdateDto;
import com.notgae.findsomething.member.dtos.RegisterForm;
import com.notgae.findsomething.member.exceptions.DuplicateMemberException;
import com.notgae.findsomething.role.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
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

    @Transactional(readOnly = true)
    public Member findByMemberId(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));

        return member;
    }
    @Transactional(readOnly = true)
    public Page<MemberDto> findAll(Pageable pageable) {
        Page<MemberDto> result = memberRepository.findAll(pageable).map(member -> MemberDto.of(member));

        return result;
    }
    @Transactional
    public void updateEnabledState(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));
        member.setEnabled(!member.isEnabled());
    }
    @Transactional
    public void updateMember(Long memberId, MemberUpdateDto dto) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));

        if (!passwordEncoder.matches(dto.getCurrentPassword(), member.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
        }

        if (dto.getDisplayName() != null && !dto.getDisplayName().isBlank()
                && !dto.getDisplayName().equals(member.getDisplayName())) {

            if (memberRepository.existsByDisplayName(dto.getDisplayName())) {
                throw new DuplicateMemberException("닉네임", dto.getDisplayName());
            }
            member.updateDisplayName(dto.getDisplayName());
        }

        if (dto.getNewPassword() != null && !dto.getNewPassword().isBlank()) {
            member.updatePassword(passwordEncoder.encode(dto.getNewPassword()));
        }
    }
}

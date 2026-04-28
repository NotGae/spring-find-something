package com.notgae.findsomething.member.service;

import com.notgae.findsomething.exceptions.ResourceNotFoundException;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.member.dtos.MemberResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 🌟 클래스 전체에 읽기 전용 트랜잭션 적용
public class MemberQueryService {

    private final MemberRepository memberRepository;

    public MemberResponseDto findByMemberId(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("회원을 찾을 수 없습니다."));

        return MemberResponseDto.builder()
                .id(member.getId())
                .displayName(member.getDisplayName())
                .role(member.getRole().name())
                .email(member.getEmail())
                .profileImage(member.getPicture())
                .provider(member.getProvider())
                .build();
    }
}
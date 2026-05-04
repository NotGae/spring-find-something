package com.notgae.findsomething.member.service;

import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.member.dtos.MemberDetails;
import com.notgae.findsomething.member.dtos.OAuthAttributes;
import com.notgae.findsomething.role.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {

        OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = new DefaultOAuth2UserService();
        OAuth2User oAuth2User = delegate.loadUser(userRequest);

        // 로그인 진행 중인 서비스 구분 (google, naver, kakao)
        String registrationId = userRequest.getClientRegistration().getRegistrationId();

        // OAuth2 로그인 진행 시 키가 되는 필드값 (PK)
        String userNameAttributeName = userRequest.getClientRegistration().getProviderDetails()
                .getUserInfoEndpoint().getUserNameAttributeName();

        // DTO 변환
        OAuthAttributes attributes = OAuthAttributes.of(registrationId, userNameAttributeName, oAuth2User.getAttributes());

        // 사용자 저장 또는 업데이트
        Member member = saveOrUpdate(attributes);

        return new MemberDetails(member, attributes.getAttributes());
    }

    private Member saveOrUpdate(OAuthAttributes attributes) {
        // 1. 소셜 ID로 가입된 회원이 있는지 먼저 확인
        Member member = memberRepository.findByProviderAndProviderId(attributes.getProvider(), attributes.getProviderId())
                .orElseGet(() -> {
                    // 2. 없다면, 이메일로 가입된 회원이 있는지 확인 (계정 연동)
                    return memberRepository.findByEmail(attributes.getEmail())
                            .map(entity -> entity.linkSocial(attributes.getProvider(), attributes.getProviderId()))
                            .orElse(attributes.toEntity(passwordEncoder)); // 3. 그것도 없다면 신규 생성
                });

        if (member.getRole() == null) {
            member.changeRole(Role.ROLE_USER);
        }

        // 프로필 사진 업데이트
        member.updatePicture(attributes.getPicture());

        Member savedMember = memberRepository.saveAndFlush(member);

        return savedMember;
    }
}
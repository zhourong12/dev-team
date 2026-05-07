package com.screencontract.service;

import com.screencontract.api.dto.WechatLoginResponse;
import com.screencontract.domain.Member;
import com.screencontract.domain.MemberRole;
import com.screencontract.repo.MemberRepository;
import com.screencontract.security.JwtService;
import com.screencontract.wechat.WeChatOAuthService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final WeChatOAuthService weChatOAuthService;
    private final MemberRepository memberRepository;
    private final JwtService jwtService;

    public AuthService(WeChatOAuthService weChatOAuthService, MemberRepository memberRepository, JwtService jwtService) {
        this.weChatOAuthService = weChatOAuthService;
        this.memberRepository = memberRepository;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public WechatLoginResponse wechatLogin(String code) {
        String openid = weChatOAuthService.codeToOpenid(code);
        return memberRepository.findByOpenid(openid)
                .map(this::toLoginResponse)
                .orElseGet(WechatLoginResponse::unbound);
    }

    private WechatLoginResponse toLoginResponse(Member m) {
        String joinCode = m.getRole() == MemberRole.PARENT ? m.getFamily().getJoinCode() : null;
        String token = jwtService.createToken(m.getId(), m.getFamily().getId(), m.getRole());
        return new WechatLoginResponse(
                true,
                token,
                m.getId(),
                m.getFamily().getId(),
                m.getRole().name(),
                m.getNickname(),
                joinCode);
    }
}

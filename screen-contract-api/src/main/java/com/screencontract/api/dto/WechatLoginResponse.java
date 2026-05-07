package com.screencontract.api.dto;

public record WechatLoginResponse(
        boolean bound,
        String token,
        Long memberId,
        Long familyId,
        String role,
        String nickname,
        String joinCode
) {
    public static WechatLoginResponse unbound() {
        return new WechatLoginResponse(false, null, null, null, null, null, null);
    }
}

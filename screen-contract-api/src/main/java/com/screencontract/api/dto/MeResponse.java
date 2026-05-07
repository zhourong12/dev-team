package com.screencontract.api.dto;

public record MeResponse(
        long memberId,
        long familyId,
        String role,
        String nickname,
        String joinCode
) {}

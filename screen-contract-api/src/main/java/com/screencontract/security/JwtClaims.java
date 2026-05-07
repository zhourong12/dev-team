package com.screencontract.security;

import com.screencontract.domain.MemberRole;

public record JwtClaims(long memberId, long familyId, MemberRole role) {}

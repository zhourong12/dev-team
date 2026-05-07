package com.screencontract.security;

import com.screencontract.domain.MemberRole;

public record MemberPrincipal(long memberId, long familyId, MemberRole role) {}

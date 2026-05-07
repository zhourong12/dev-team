package com.screencontract.api;

import com.screencontract.security.MemberPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static MemberPrincipal principal() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof MemberPrincipal p)) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "未登录");
        }
        return p;
    }
}

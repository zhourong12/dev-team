package com.screencontract.api;

import com.screencontract.api.dto.ActiveSessionResponse;
import com.screencontract.api.dto.EndSessionResponse;
import com.screencontract.api.dto.StartSessionResponse;
import com.screencontract.domain.MemberRole;
import com.screencontract.service.SessionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping("/start")
    public StartSessionResponse start() {
        var p = SecurityUtils.principal();
        if (p.role() != MemberRole.CHILD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅孩子可开始计时");
        }
        return sessionService.start(p.memberId());
    }

    @PostMapping("/{sessionId}/end")
    public EndSessionResponse end(@PathVariable long sessionId) {
        var p = SecurityUtils.principal();
        if (p.role() != MemberRole.CHILD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅孩子可结束计时");
        }
        return sessionService.end(p.memberId(), sessionId);
    }

    @GetMapping("/active")
    public ActiveSessionResponse active() {
        var p = SecurityUtils.principal();
        if (p.role() != MemberRole.CHILD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅孩子可查询计时状态");
        }
        return sessionService.activeForChild(p.memberId());
    }
}

package com.screencontract.service;

import com.screencontract.api.ApiException;
import com.screencontract.api.dto.ActiveSessionResponse;
import com.screencontract.api.dto.EndSessionResponse;
import com.screencontract.api.dto.StartSessionResponse;
import com.screencontract.domain.Member;
import com.screencontract.domain.MemberRole;
import com.screencontract.domain.ScreenSession;
import com.screencontract.domain.SessionStatus;
import com.screencontract.repo.MemberRepository;
import com.screencontract.repo.ScreenSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class SessionService {

    private final MemberRepository memberRepository;
    private final ScreenSessionRepository screenSessionRepository;

    public SessionService(MemberRepository memberRepository, ScreenSessionRepository screenSessionRepository) {
        this.memberRepository = memberRepository;
        this.screenSessionRepository = screenSessionRepository;
    }

    @Transactional
    public StartSessionResponse start(long childMemberId) {
        Member m = memberRepository.findById(childMemberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (m.getRole() != MemberRole.CHILD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅孩子可开始计时");
        }
        screenSessionRepository.findByChildMember_IdAndStatus(m.getId(), SessionStatus.ACTIVE)
                .ifPresent(s -> {
                    throw new ApiException(HttpStatus.CONFLICT, "已有进行中的娱乐计时");
                });
        ScreenSession s = new ScreenSession();
        s.setChildMember(m);
        s.setStartedAt(Instant.now());
        s.setStatus(SessionStatus.ACTIVE);
        s = screenSessionRepository.save(s);
        return new StartSessionResponse(s.getId(), s.getStartedAt());
    }

    @Transactional
    public EndSessionResponse end(long childMemberId, long sessionId) {
        ScreenSession s = screenSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "会话不存在"));
        if (!s.getChildMember().getId().equals(childMemberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "不能结束他人的计时");
        }
        if (s.getStatus() != SessionStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "该计时已结束");
        }
        Instant end = Instant.now();
        int sec = (int) Duration.between(s.getStartedAt(), end).getSeconds();
        if (sec < 0) {
            sec = 0;
        }
        s.setEndedAt(end);
        s.setDurationSeconds(sec);
        s.setStatus(SessionStatus.COMPLETED);
        screenSessionRepository.save(s);
        return new EndSessionResponse(sec);
    }

    @Transactional(readOnly = true)
    public ActiveSessionResponse activeForChild(long childMemberId) {
        Member m = memberRepository.findById(childMemberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (m.getRole() != MemberRole.CHILD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅孩子可查询计时状态");
        }
        Optional<ScreenSession> opt = screenSessionRepository.findByChildMember_IdAndStatus(
                m.getId(), SessionStatus.ACTIVE);
        return opt
                .map(s -> new ActiveSessionResponse(true, s.getId(), s.getStartedAt().toString()))
                .orElseGet(ActiveSessionResponse::none);
    }
}

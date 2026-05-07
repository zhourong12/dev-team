package com.screencontract.service;

import com.screencontract.api.ApiException;
import com.screencontract.api.dto.TodaySummaryResponse;
import com.screencontract.domain.*;
import com.screencontract.repo.FamilyContractRepository;
import com.screencontract.repo.MemberRepository;
import com.screencontract.repo.ScreenSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class SummaryService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final MemberRepository memberRepository;
    private final FamilyContractRepository contractRepository;
    private final ScreenSessionRepository screenSessionRepository;

    public SummaryService(
            MemberRepository memberRepository,
            FamilyContractRepository contractRepository,
            ScreenSessionRepository screenSessionRepository) {
        this.memberRepository = memberRepository;
        this.contractRepository = contractRepository;
        this.screenSessionRepository = screenSessionRepository;
    }

    @Transactional(readOnly = true)
    public TodaySummaryResponse today(long requestMemberId, long familyId) {
        Member me = memberRepository.findById(requestMemberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (!me.getFamily().getId().equals(familyId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "不在该家庭");
        }
        FamilyContract contract = contractRepository.findByFamily_Id(familyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "契约不存在"));
        int limitMin = contract.getDailyLimitMinutes();
        int limitSec = limitMin * 60;

        ZonedDateTime startZ = ZonedDateTime.now(ZONE).toLocalDate().atStartOfDay(ZONE);
        Instant dayStart = startZ.toInstant();
        Instant dayEnd = startZ.plusDays(1).toInstant();

        List<Member> children = memberRepository.findByFamily_Id(familyId).stream()
                .filter(m -> m.getRole() == MemberRole.CHILD)
                .toList();

        int used = 0;
        boolean anyCompleted = false;
        List<TodaySummaryResponse.SessionItem> items = new ArrayList<>();

        for (Member child : children) {
            List<ScreenSession> list = screenSessionRepository.findByChildAndDay(child.getId(), dayStart, dayEnd);
            list.sort(Comparator.comparing(ScreenSession::getStartedAt));
            for (ScreenSession s : list) {
                int sec;
                if (s.getStatus() == SessionStatus.COMPLETED) {
                    sec = s.getDurationSeconds();
                    anyCompleted = true;
                } else {
                    sec = (int) Duration.between(s.getStartedAt(), Instant.now()).getSeconds();
                    if (sec < 0) {
                        sec = 0;
                    }
                }
                used += sec;
                items.add(new TodaySummaryResponse.SessionItem(
                        s.getId(),
                        child.getNickname(),
                        s.getStatus().name(),
                        s.getStatus() == SessionStatus.COMPLETED ? s.getDurationSeconds() : sec,
                        s.getStartedAt().toString()));
            }
        }

        boolean underLimit = used <= limitSec;
        boolean sealEligible = anyCompleted && underLimit;

        return new TodaySummaryResponse(limitMin, used, underLimit, sealEligible, items);
    }
}

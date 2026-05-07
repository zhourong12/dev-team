package com.screencontract.service;

import com.screencontract.api.ApiException;
import com.screencontract.api.dto.ContractHistoryItem;
import com.screencontract.api.dto.DailyHistoryItem;
import com.screencontract.domain.FamilyContract;
import com.screencontract.domain.Member;
import com.screencontract.domain.ScreenSession;
import com.screencontract.domain.SessionStatus;
import com.screencontract.repo.ContractChangeLogRepository;
import com.screencontract.repo.FamilyContractRepository;
import com.screencontract.repo.MemberRepository;
import com.screencontract.repo.ScreenSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HistoryService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final MemberRepository memberRepository;
    private final FamilyContractRepository contractRepository;
    private final ScreenSessionRepository screenSessionRepository;
    private final ContractChangeLogRepository contractChangeLogRepository;

    public HistoryService(
            MemberRepository memberRepository,
            FamilyContractRepository contractRepository,
            ScreenSessionRepository screenSessionRepository,
            ContractChangeLogRepository contractChangeLogRepository) {
        this.memberRepository = memberRepository;
        this.contractRepository = contractRepository;
        this.screenSessionRepository = screenSessionRepository;
        this.contractChangeLogRepository = contractChangeLogRepository;
    }

    @Transactional(readOnly = true)
    public List<DailyHistoryItem> dailyHistory(long requestMemberId, long familyId, int days) {
        assertMemberOfFamily(requestMemberId, familyId);
        int d = Math.min(90, Math.max(1, days));
        FamilyContract contract = contractRepository.findByFamily_Id(familyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "契约不存在"));
        int limitSec = contract.getDailyLimitMinutes() * 60;

        LocalDate today = ZonedDateTime.now(ZONE).toLocalDate();
        LocalDate fromDate = today.minusDays(d - 1L);
        Instant fromInstant = fromDate.atStartOfDay(ZONE).toInstant();
        Instant toInstant = today.plusDays(1).atStartOfDay(ZONE).toInstant();

        List<ScreenSession> sessions =
                screenSessionRepository.findByFamilyAndStartedBetween(familyId, fromInstant, toInstant);

        Map<LocalDate, List<ScreenSession>> byDay = new HashMap<>();
        for (ScreenSession s : sessions) {
            LocalDate day = s.getStartedAt().atZone(ZONE).toLocalDate();
            byDay.computeIfAbsent(day, k -> new ArrayList<>()).add(s);
        }

        ZonedDateTime nowZ = ZonedDateTime.now(ZONE);
        List<DailyHistoryItem> out = new ArrayList<>();
        for (LocalDate day = fromDate; !day.isAfter(today); day = day.plusDays(1)) {
            List<ScreenSession> list = byDay.getOrDefault(day, List.of());
            int used = 0;
            for (ScreenSession s : list) {
                used += usedSecondsOnDay(s, day, nowZ);
            }
            int sessionCount = list.size();
            boolean underLimit = used <= limitSec;
            out.add(new DailyHistoryItem(day.toString(), used, sessionCount, underLimit));
        }
        return out;
    }

    private static int usedSecondsOnDay(ScreenSession s, LocalDate day, ZonedDateTime nowZ) {
        ZonedDateTime startZ = s.getStartedAt().atZone(ZONE);
        if (!startZ.toLocalDate().equals(day)) {
            return 0;
        }
        ZonedDateTime dayEndExclusive = day.plusDays(1).atStartOfDay(ZONE);
        ZonedDateTime endZ;
        if (s.getStatus() == SessionStatus.COMPLETED && s.getEndedAt() != null) {
            endZ = s.getEndedAt().atZone(ZONE);
        } else {
            endZ = nowZ;
        }
        if (endZ.isAfter(dayEndExclusive)) {
            endZ = dayEndExclusive;
        }
        ZonedDateTime segStart = startZ;
        if (segStart.isBefore(day.atStartOfDay(ZONE))) {
            segStart = day.atStartOfDay(ZONE);
        }
        if (endZ.isBefore(segStart)) {
            return 0;
        }
        return (int) Duration.between(segStart, endZ).getSeconds();
    }

    @Transactional(readOnly = true)
    public List<ContractHistoryItem> contractHistory(long requestMemberId, long familyId, int limit) {
        assertMemberOfFamily(requestMemberId, familyId);
        int lim = Math.min(100, Math.max(1, limit));
        return contractChangeLogRepository.findByFamily_IdOrderByChangedAtDesc(familyId).stream()
                .limit(lim)
                .map(
                        log -> new ContractHistoryItem(
                                log.getId(),
                                log.getChangedAt(),
                                log.getDailyLimitMinutes(),
                                log.getStickerThemeId(),
                                log.getChangedBy().getNickname(),
                                log.getReason()))
                .toList();
    }

    private void assertMemberOfFamily(long memberId, long familyId) {
        Member m = memberRepository.findById(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (!m.getFamily().getId().equals(familyId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "不在该家庭");
        }
    }
}

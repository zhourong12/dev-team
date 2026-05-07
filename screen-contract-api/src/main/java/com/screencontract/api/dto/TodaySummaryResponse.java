package com.screencontract.api.dto;

import java.util.List;

public record TodaySummaryResponse(
        int dailyLimitMinutes,
        int usedSeconds,
        boolean underLimit,
        boolean sealEligible,
        List<SessionItem> sessions
) {
    public record SessionItem(long id, String childNickname, String status, int durationSeconds, String startedAt) {}
}

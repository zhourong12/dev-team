package com.screencontract.api.dto;

public record DailyHistoryItem(
        String date,
        int usedSeconds,
        int sessionCount,
        boolean underLimit
) {}

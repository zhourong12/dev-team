package com.screencontract.api.dto;

import java.time.Instant;

public record ContractHistoryItem(
        long id,
        Instant changedAt,
        int dailyLimitMinutes,
        int stickerThemeId,
        String operatorNickname,
        String reason
) {}

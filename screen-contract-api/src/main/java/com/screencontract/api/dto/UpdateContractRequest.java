package com.screencontract.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateContractRequest(
        @NotNull @Min(5) @Max(240) Integer dailyLimitMinutes,
        @NotNull @Min(1) @Max(4) Integer stickerThemeId
) {}

package com.screencontract.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFamilyRequest(
        @NotBlank @Size(max = 32) String parentNickname,
        @NotBlank String jsCode
) {}

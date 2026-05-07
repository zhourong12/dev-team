package com.screencontract.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JoinFamilyRequest(
        @NotBlank @Pattern(regexp = "\\d{6}") String joinCode,
        @NotBlank @Size(max = 32) String childNickname,
        @NotBlank String jsCode
) {}

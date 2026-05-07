package com.screencontract.api.dto;

import java.time.Instant;

public record StartSessionResponse(long sessionId, Instant startedAt) {}

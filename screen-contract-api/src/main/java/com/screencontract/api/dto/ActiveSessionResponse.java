package com.screencontract.api.dto;



public record ActiveSessionResponse(boolean active, Long sessionId, String startedAt) {

    public static ActiveSessionResponse none() {

        return new ActiveSessionResponse(false, null, null);

    }

}


package com.krikbuzz.backend.dto;

import java.time.Instant;

public record BallResponse(
    String type,
    String matchId,
    Long seq,
    Integer innings,
    Integer over,
    Integer ball,
    Integer runs,
    Boolean wicket,
    Boolean legalDelivery,
    String extraType,
    String commentary,
    Instant timestamp
) {
}

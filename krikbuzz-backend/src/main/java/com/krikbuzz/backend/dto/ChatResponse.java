package com.krikbuzz.backend.dto;

import java.time.Instant;

public record ChatResponse(
    Long id,
    String matchId,
    Long userId,
    String userName,
    String text,
    String type,
    Instant timestamp
) {
}

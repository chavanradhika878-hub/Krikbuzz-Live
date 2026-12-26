package com.krikbuzz.backend.dto;

import java.time.Instant;

public record PredictionResponse(
    Long id,
    Integer innings,
    Integer over,
    String bucket,
    Integer pointsAwarded,
    Instant createdAt
) {
}

package com.krikbuzz.backend.dto;

public record LeaderboardResponse(
    Integer rank,
    Long userId,
    String name,
    String email,
    Integer points
) {
}

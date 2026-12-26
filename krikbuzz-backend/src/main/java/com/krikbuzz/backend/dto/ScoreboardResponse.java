package com.krikbuzz.backend.dto;

public record ScoreboardResponse(
    String matchId,
    String status,
    Integer innings,
    String battingTeam,
    String bowlingTeam,
    Integer runs,
    Integer wickets,
    Integer overs,
    Integer ballsInOver,
    String oversDisplay,
    Double runRate,
    Integer ballsRemaining,
    Integer target,
    Integer runsRequired
) {
}

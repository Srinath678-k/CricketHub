package com.crickethub.dto;

public record MyLiveMatchDto(
    Long matchId,
    String matchTitle,
    String format,
    String team1Name,
    String team1ShortCode,
    String team2Name,
    String team2ShortCode,
    String battingTeamName,
    Integer totalRuns,
    Integer totalWickets,
    String oversCompleted,
    Integer oversLimit
) {
}

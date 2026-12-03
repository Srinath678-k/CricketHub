package com.crickethub.dto;

import java.time.LocalDate;

public record TournamentFixtureDto(
    Long id,
    Long tournamentId,
    String tournamentName,
    String matchTitle,
    Long team1Id,
    String team1Name,
    String team1ShortCode,
    Long team2Id,
    String team2Name,
    String team2ShortCode,
    String format,
    Integer overs,
    LocalDate matchDate,
    String matchTime,
    String venue,
    String status,
    String stage,
    Integer fixtureNumber,
    String resultSummary,
    String winningTeamName,
    String cancellationReason
) {
}

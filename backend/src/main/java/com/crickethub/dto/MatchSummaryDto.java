package com.crickethub.dto;

import java.time.LocalDate;

public record MatchSummaryDto(
    Long id,
    String matchTitle,
    Long team1Id,
    String team1Name,
    String team1ShortCode,
    Long team1CaptainId,
    Long team2Id,
    String team2Name,
    String team2ShortCode,
    Long team2CaptainId,
    Long createdById,
    Long tournamentId,
    String tournamentName,
    String format,
    Integer overs,
    LocalDate matchDate,
    String matchTime,
    String venue,
    String status,
    String tossWinner,
    String tossDecision,
    String resultSummary,
    String winningTeamName,
    String playerOfTheMatch,
    String description
) {
}

package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record MatchRequest(
    String matchTitle,

    @NotNull(message = "Team 1 ID is required")
    Long team1Id,

    @NotNull(message = "Team 2 ID is required")
    Long team2Id,

    Long tournamentId,

    @NotNull(message = "Match date is required")
    LocalDate matchDate,

    @NotBlank(message = "Match time is required")
    String matchTime,

    @NotBlank(message = "Venue is required")
    String venue,

    @NotBlank(message = "Match format is required")
    String format,

    @Min(1)
    @Max(50)
    Integer overs,

    String status,
    String tossWinner,
    String tossDecision,
    String resultSummary,
    String winningTeamName,
    String description
) {
}

package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateFixtureRequest(
    @NotNull(message = "Team 1 is required")
    Long team1Id,

    @NotNull(message = "Team 2 is required")
    Long team2Id,

    String matchTitle,
    String format,

    @Min(1) @Max(50)
    Integer overs,

    @NotNull(message = "Match date is required")
    LocalDate matchDate,

    @NotBlank(message = "Match time is required")
    String matchTime,

    @NotBlank(message = "Venue is required")
    String venue,

    String stage,
    Integer fixtureNumber
) {
}

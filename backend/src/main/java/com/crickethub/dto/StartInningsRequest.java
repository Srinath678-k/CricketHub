package com.crickethub.dto;

import jakarta.validation.constraints.NotNull;

public record StartInningsRequest(
    @NotNull(message = "Batting team ID is required")
    Long battingTeamId,

    @NotNull(message = "Bowling team ID is required")
    Long bowlingTeamId,

    Long strikerId,
    Long nonStrikerId,
    Long bowlerId
) {
}

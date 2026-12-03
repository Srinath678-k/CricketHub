package com.crickethub.dto;

public record PlayerCareerStatsDto(
    PlayerSummaryDto player,
    BattingStatsDto batting,
    BowlingStatsDto bowling
) {
}

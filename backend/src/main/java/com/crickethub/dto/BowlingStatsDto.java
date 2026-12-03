package com.crickethub.dto;

public record BowlingStatsDto(
    long matchesPlayed,
    long inningsBowled,
    String oversBowled,
    long legalBallsBowled,
    long maidens,
    long runsConceded,
    long wickets,
    double bowlingAverage,
    double economyRate,
    double bowlingStrikeRate,
    String bestBowlingFigures,
    long fiveWicketHauls,
    long tenWicketMatchHauls
) {
}

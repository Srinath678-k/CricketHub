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
    long tenWicketMatchHauls,
    long wides,
    long noBalls
) {
    public BowlingStatsDto(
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
        this(
            matchesPlayed, inningsBowled, oversBowled, legalBallsBowled, maidens,
            runsConceded, wickets, bowlingAverage, economyRate, bowlingStrikeRate,
            bestBowlingFigures, fiveWicketHauls, tenWicketMatchHauls, 0L, 0L
        );
    }
}

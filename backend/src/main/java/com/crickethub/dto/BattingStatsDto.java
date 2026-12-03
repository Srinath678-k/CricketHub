package com.crickethub.dto;

public record BattingStatsDto(
    long matchesPlayed,
    long inningsPlayed,
    long totalRuns,
    String highestScore,
    int highestScoreRuns,
    double battingAverage,
    double strikeRate,
    long ballsFaced,
    long fours,
    long sixes,
    long halfCenturies,
    long centuries,
    long notOuts,
    long ducks
) {
}

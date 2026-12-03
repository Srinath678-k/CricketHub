package com.crickethub.dto;

public record AllRounderRankingRowDto(
    int rank,
    Long playerId,
    String playerName,
    String profileImageUrl,
    String nationality,
    String teamName,
    long matches,
    long runs,
    long wickets,
    double battingAverage,
    double bowlingEconomy,
    double combinedRating
) {
}

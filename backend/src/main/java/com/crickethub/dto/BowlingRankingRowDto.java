package com.crickethub.dto;

public record BowlingRankingRowDto(
    int rank,
    Long playerId,
    String playerName,
    String profileImageUrl,
    String nationality,
    String teamName,
    long matches,
    long inningsBowled,
    String oversBowled,
    long wickets,
    long runsConceded,
    double average,
    double economy,
    double strikeRate,
    long fiveWicketHauls,
    String bestFigures
) {
}

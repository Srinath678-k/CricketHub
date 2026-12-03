package com.crickethub.dto;

public record BattingRankingRowDto(
    int rank,
    Long playerId,
    String playerName,
    String profileImageUrl,
    String nationality,
    String teamName,
    long matches,
    long innings,
    long runs,
    double average,
    double strikeRate,
    String highestScore,
    long centuries,
    long halfCenturies,
    long fours,
    long sixes
) {
}

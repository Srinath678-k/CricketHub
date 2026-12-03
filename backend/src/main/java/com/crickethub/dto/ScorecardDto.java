package com.crickethub.dto;

import java.util.List;

public record ScorecardDto(
    Long inningsId,
    Long matchId,
    Integer inningsNumber,
    String battingTeamName,
    String bowlingTeamName,
    Integer totalRuns,
    Integer totalWickets,
    String oversCompleted,
    Integer wides,
    Integer noBalls,
    Integer byes,
    Integer legByes,
    Integer totalExtras,
    String status,
    List<BatterRowDto> batting,
    List<BowlerRowDto> bowling,
    List<FallOfWicketDto> fallOfWickets
) {
    public record BatterRowDto(
        Long playerId,
        String playerName,
        Integer runs,
        Integer ballsFaced,
        Integer fours,
        Integer sixes,
        double strikeRate,
        boolean out,
        String dismissalText
    ) {}

    public record BowlerRowDto(
        Long playerId,
        String playerName,
        String overs,
        Integer maidens,
        Integer runsConceded,
        Integer wicketsTaken,
        double economy
    ) {}

    public record FallOfWicketDto(
        Integer wicketNumber,
        String score,
        String over,
        String dismissedPlayerName
    ) {}
}

package com.crickethub.dto;

import java.util.List;

public record PlayerCareerStatsDto(
    PlayerSummaryDto player,
    BattingStatsDto batting,
    BowlingStatsDto bowling,
    FieldingStatsDto fielding,
    List<FormatStatsBreakdownDto> formatBreakdown,
    List<TournamentStatsBreakdownDto> tournamentBreakdown
) {
    public PlayerCareerStatsDto(
        PlayerSummaryDto player,
        BattingStatsDto batting,
        BowlingStatsDto bowling
    ) {
        this(player, batting, bowling, FieldingStatsDto.unavailable(), List.of(), List.of());
    }

    public record FormatStatsBreakdownDto(
        String format,
        long matches,
        long inningsBatted,
        long runs,
        double battingAverage,
        double strikeRate,
        String highestScore,
        long wickets,
        double economyRate,
        String bestBowling
    ) {}

    public record TournamentStatsBreakdownDto(
        Long tournamentId,
        String tournamentName,
        String season,
        long matches,
        long runs,
        double battingAverage,
        long wickets,
        double economyRate
    ) {}
}

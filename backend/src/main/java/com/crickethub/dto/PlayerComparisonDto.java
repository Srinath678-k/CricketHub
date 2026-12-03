package com.crickethub.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PlayerComparisonDto(
    String formatScope,
    List<ComparedPlayerDto> players
) {
    public record ComparedPlayerDto(
        PlayerSummaryDto player,
        BattingStatsDto batting,
        BowlingStatsDto bowling,
        Map<String, BattingStatsDto> formatBreakdown,
        List<PlayerMatchHistoryDto> recentMatches
    ) {}

    public record RankingHistoryDto(
        Long playerId,
        String category,
        String format,
        Integer currentRank,
        Integer previousRank,
        Integer rankMovement,
        List<SnapshotPoint> history
    ) {}

    public record SnapshotPoint(
        Integer rankPosition,
        Double ratingPoints,
        Instant recordedAt
    ) {}
}

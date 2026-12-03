package com.crickethub.dto;

import java.util.List;

public record MatchAnalysisDto(
    Long matchId,
    String matchTitle,
    String format,
    String status,
    String resultSummary,
    List<InningsAnalysisDto> innings
) {
    public record InningsAnalysisDto(
        Integer inningsNumber,
        String battingTeamName,
        Integer totalRuns,
        Integer totalWickets,
        String oversCompleted,
        double runRate,
        Integer powerplayRuns,
        Integer powerplayWickets,
        Integer wides,
        Integer noBalls,
        Integer byes,
        Integer legByes,
        Integer totalExtras,
        List<OverSummaryDto> overProgression,
        List<PartnershipDto> partnerships,
        List<ScorecardDto.BatterRowDto> topBatters,
        List<ScorecardDto.BowlerRowDto> topBowlers
    ) {}
}

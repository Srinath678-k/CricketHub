package com.crickethub.dto;

import java.util.List;

public record MatchScorecardDto(
    Long matchId,
    String matchTitle,
    String format,
    String status,
    String resultSummary,
    List<InningsDetailScorecardDto> innings
) {
    public record InningsDetailScorecardDto(
        ScorecardDto scorecard,
        List<PartnershipDto> partnerships,
        Integer powerplayRuns,
        Integer powerplayWickets,
        List<OverSummaryDto> overSummary
    ) {}
}

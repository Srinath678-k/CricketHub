package com.crickethub.dto;

import java.util.List;

public record KnockoutBracketDto(
    Long tournamentId,
    String tournamentName,
    String tournamentType,
    List<BracketRoundDto> rounds,
    String championTeamName
) {
    public record BracketRoundDto(
        String stage,
        String label,
        List<BracketMatchDto> matches
    ) {}

    public record BracketMatchDto(
        Long fixtureId,
        Integer fixtureNumber,
        String matchTitle,
        String team1Name,
        String team1ShortCode,
        String team2Name,
        String team2ShortCode,
        String status,
        String winnerName,
        String resultSummary,
        String nextRoundLabel
    ) {}
}

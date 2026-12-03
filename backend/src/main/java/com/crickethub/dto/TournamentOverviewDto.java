package com.crickethub.dto;

import java.util.List;

public record TournamentOverviewDto(
    Long tournamentId,
    String tournamentName,
    String status,
    String tournamentType,
    int totalTeams,
    int matchesPlayed,
    int matchesRemaining,
    int totalFixtures,
    int progressPercent,
    List<PointsTableDto.StandingRowDto> leaders,
    List<TournamentFixtureDto> upcomingFixtures,
    List<TournamentFixtureDto> latestResults
) {
}

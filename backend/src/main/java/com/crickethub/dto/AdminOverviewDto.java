package com.crickethub.dto;

public record AdminOverviewDto(
    long totalUsers,
    long totalTeams,
    long totalPlayers,
    long totalMatches,
    long totalTournaments,
    long activeMatches,
    long usersLast7Days,
    long matchesLast7Days
) {
}

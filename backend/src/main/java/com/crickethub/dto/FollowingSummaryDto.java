package com.crickethub.dto;

import java.util.List;

public record FollowingSummaryDto(
    List<FollowedTeamDto> teams,
    List<FollowedPlayerDto> players,
    List<FollowedTournamentDto> tournaments
) {
    public record FollowedTeamDto(
        Long id,
        String name,
        String shortName,
        String city
    ) {}

    public record FollowedPlayerDto(
        Long id,
        String fullName,
        String playingRole,
        String nationality
    ) {}

    public record FollowedTournamentDto(
        Long id,
        String name,
        String format,
        String status,
        String season
    ) {}
}

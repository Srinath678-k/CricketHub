package com.crickethub.dto;

import jakarta.validation.constraints.NotNull;

public class TeamSquadDtos {

    public record SquadMemberRequest(
        @NotNull(message = "Player ID is required")
        Long playerId,
        String playingRole
    ) {}

    public record LeadershipRequest(
        Long captainPlayerId,
        Long viceCaptainPlayerId
    ) {}

    public record TeamStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
    ) {}
}

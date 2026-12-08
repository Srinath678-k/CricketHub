package com.crickethub.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record PlayingXiDto(
    Long matchId,
    Long teamId,
    String teamName,
    List<PlayingXiEntryDto> players
) {
    public record PlayingXiEntryDto(
        Long playerId,
        String playerName,
        String playingRole,
        int battingOrder,
        boolean captain,
        boolean wicketkeeper,
        boolean substitute
    ) {
        public PlayingXiEntryDto(
            Long playerId,
            String playerName,
            String playingRole,
            int battingOrder,
            boolean captain,
            boolean wicketkeeper
        ) {
            this(playerId, playerName, playingRole, battingOrder, captain, wicketkeeper, false);
        }
    }

    public record SetPlayingXiRequest(
        @NotNull(message = "Team ID is required")
        Long teamId,

        @NotEmpty(message = "Playing XI players are required")
        @Valid
        List<PlayingXiPlayerInput> players
    ) {}

    public record PlayingXiPlayerInput(
        @NotNull Long playerId,
        @Min(1) @Max(15) int battingOrder,
        boolean captain,
        boolean wicketkeeper,
        boolean substitute
    ) {
        public PlayingXiPlayerInput(Long playerId, int battingOrder, boolean captain, boolean wicketkeeper) {
            this(playerId, battingOrder, captain, wicketkeeper, false);
        }
    }
}

package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class TournamentManagementDtos {

    public record TeamRegistrationRequest(
        @NotNull(message = "Team ID is required")
        Long teamId
    ) {}

    public record RegistrationStatusRequest(
        @NotBlank(message = "Status is required")
        String status // APPROVED, REJECTED
    ) {}

    public record TournamentStatusRequest(
        @NotBlank(message = "Status is required")
        String status
    ) {}

    public record TeamRegistrationDto(
        Long id,
        Long tournamentId,
        Long teamId,
        String teamName,
        String shortCode,
        boolean teamActive,
        String status,
        Instant registeredAt,
        Instant reviewedAt
    ) {}

    public record GenerateFixturesRequest(
        @NotBlank(message = "Schedule mode is required")
        String mode, // SINGLE_ROUND_ROBIN, DOUBLE_ROUND_ROBIN, KNOCKOUT, QUARTER_FINAL, SEMI_FINAL, FINAL
        LocalDate startDate,
        String matchTime,
        String venue,
        Integer overs,
        Integer daysBetweenRounds
    ) {}

    public record DraftFixtureDto(
        int fixtureNumber,
        int roundNumber,
        String stage,
        Long team1Id,
        String team1Name,
        Long team2Id,
        String team2Name,
        boolean bye,
        LocalDate matchDate,
        String matchTime,
        String venue
    ) {}

    public record FixturePreviewDto(
        Long tournamentId,
        String mode,
        int approvedTeamsCount,
        List<String> byeTeams,
        List<DraftFixtureDto> fixtures
    ) {}

    public record AdvanceKnockoutRequest(
        String fromStage, // LEAGUE, QUARTER_FINAL, SEMI_FINAL (optional -> auto-detect)
        LocalDate matchDate,
        String matchTime,
        String venue,
        Integer overs
    ) {}
}

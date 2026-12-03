package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record TournamentRequest(
    @NotBlank(message = "Tournament name is required")
    String name,

    String shortCode,
    String logoUrl,
    String season,

    @NotBlank(message = "Organizer name is required")
    String organizerName,

    @NotBlank(message = "Location is required")
    String location,

    @NotNull(message = "Start date is required")
    LocalDate startDate,

    @NotNull(message = "End date is required")
    LocalDate endDate,

    @NotNull(message = "Registration deadline is required")
    LocalDate registrationDeadline,

    @NotBlank(message = "Format is required")
    String format,

    @NotBlank(message = "Tournament type is required")
    String tournamentType,

    @Min(2)
    @Max(32)
    Integer maxTeams,

    String status,
    String entryFee,
    String contactDetails,
    String description,
    List<Long> participatingTeamIds,
    String venueInfo,
    String rulesSummary,
    Integer winPoints,
    Integer tiePoints,
    Integer noResultPoints,
    Integer lossPoints,
    Integer qualifiersCount,
    String tieBreakerRule,
    Boolean excludeNoResultFromNrr
) {
}

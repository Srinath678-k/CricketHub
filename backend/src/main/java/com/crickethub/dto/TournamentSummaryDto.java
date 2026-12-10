package com.crickethub.dto;

import java.time.LocalDate;
import java.util.List;

public record TournamentSummaryDto(
    Long id,
    String name,
    String shortCode,
    String logoUrl,
    String season,
    Long organizerId,
    String organizerName,
    String location,
    LocalDate startDate,
    LocalDate endDate,
    LocalDate registrationDeadline,
    String format,
    String tournamentType,
    Integer maxTeams,
    String status,
    String description,
    List<TeamSummaryDto> participatingTeams,
    String venueInfo,
    String rulesSummary,
    Integer winPoints,
    Integer tiePoints,
    Integer noResultPoints,
    Integer lossPoints,
    Integer qualifiersCount,
    String tieBreakerRule,
    boolean excludeNoResultFromNrr
) {
}

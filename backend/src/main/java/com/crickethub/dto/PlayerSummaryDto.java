package com.crickethub.dto;

import java.time.LocalDate;

public record PlayerSummaryDto(
    Long id,
    String fullName,
    String profileImageUrl,
    LocalDate dateOfBirth,
    String nationality,
    String battingStyle,
    String bowlingStyle,
    String playingRole,
    Integer jerseyNumber,
    Long currentTeamId,
    String currentTeamName,
    boolean active,
    String bio
) {
}

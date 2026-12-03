package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record MatchAvailabilityDto(
    Long id,
    Long matchId,
    Long userId,
    String fullName,
    Long playerId,
    String status,
    String note,
    Instant updatedAt
) {
    public record UpdateAvailabilityRequest(
        @NotBlank(message = "Availability status is required (YES, NO, MAYBE)")
        String status,
        @Size(max = 250)
        String note
    ) {}
}

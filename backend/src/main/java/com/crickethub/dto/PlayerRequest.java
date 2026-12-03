package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PlayerRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100)
    String fullName,

    @Size(max = 500)
    String profileImageUrl,

    LocalDate dateOfBirth,

    @Size(max = 80)
    String nationality,

    @Size(max = 30)
    String battingStyle,

    @Size(max = 50)
    String bowlingStyle,

    @NotBlank(message = "Playing role is required")
    String playingRole,

    @Min(1)
    @Max(999)
    Integer jerseyNumber,

    Long currentTeamId,

    Boolean active,

    @Size(max = 500)
    String bio
) {
}

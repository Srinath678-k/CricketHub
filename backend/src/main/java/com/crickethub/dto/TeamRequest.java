package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeamRequest(
    @NotBlank(message = "Team name is required")
    @Size(min = 3, max = 120)
    String name,

    @NotBlank(message = "Short name is required")
    @Size(min = 2, max = 10)
    String shortCode,

    @Size(max = 500)
    String logoUrl,

    @Size(max = 80)
    String country,

    @NotBlank(message = "Location is required")
    String location,

    @Size(max = 100)
    String coachName,

    @Size(max = 100)
    String captainName,

    @Size(max = 150)
    String homeGround,

    @NotBlank(message = "Playing format is required")
    String format,

    @Size(max = 40)
    String category,

    @Min(11)
    @Max(35)
    Integer maxCapacity,

    @Size(max = 600)
    String description
) {
}

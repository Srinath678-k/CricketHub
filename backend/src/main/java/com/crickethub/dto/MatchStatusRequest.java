package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MatchStatusRequest(
    @NotBlank(message = "Match status is required")
    String status,

    @Size(max = 255)
    String reason
) {
}

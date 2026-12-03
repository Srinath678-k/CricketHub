package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record UserActivityDto(
    Long id,
    String entityType,
    Long entityId,
    String entityTitle,
    String targetLink,
    Instant viewedAt
) {
    public record RecordActivityRequest(
        @NotBlank String entityType,
        @NotNull Long entityId,
        @NotBlank String entityTitle,
        String targetLink
    ) {}
}

package com.crickethub.dto;

import jakarta.validation.constraints.Size;

import java.time.Instant;

public record TeamJoinRequestDto(
    Long id,
    Long teamId,
    String teamName,
    Long userId,
    String fullName,
    String username,
    Long playerId,
    String preferredRole,
    String message,
    String status,
    Instant createdAt
) {
    public record CreateJoinRequest(
        @Size(max = 60) String preferredRole,
        @Size(max = 400) String message
    ) {}
}

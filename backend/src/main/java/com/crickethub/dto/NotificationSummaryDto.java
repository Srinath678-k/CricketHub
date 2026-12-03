package com.crickethub.dto;

import java.time.Instant;

public record NotificationSummaryDto(
    Long id,
    Long userId,
    String category,
    String notificationType,
    String title,
    String message,
    String description,
    String targetLink,
    Long relatedMatchId,
    Long relatedTeamId,
    Long relatedPlayerId,
    boolean read,
    Instant createdAt
) {
}

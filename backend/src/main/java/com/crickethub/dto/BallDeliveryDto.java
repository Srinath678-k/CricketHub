package com.crickethub.dto;

import java.time.Instant;

public record BallDeliveryDto(
    Long id,
    Integer sequenceNumber,
    Integer overNumber,
    Integer ballNumber,
    String overLabel,
    String strikerName,
    String bowlerName,
    Integer runsScored,
    String extraType,
    Integer extraRuns,
    boolean wicket,
    String wicketType,
    String dismissedPlayerName,
    boolean legalDelivery,
    String badge,
    String commentary,
    Instant deliveredAt
) {
}

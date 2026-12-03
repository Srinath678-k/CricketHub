package com.crickethub.dto;

import java.time.LocalDate;

public record UpdateFixtureRequest(
    LocalDate matchDate,
    String matchTime,
    String venue,
    String status,
    String stage,
    Integer fixtureNumber,
    String cancellationReason,
    String resultSummary
) {
}

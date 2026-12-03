package com.crickethub.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresInMs,
    UserSummaryDto user
) {
}

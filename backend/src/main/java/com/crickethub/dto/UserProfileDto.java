package com.crickethub.dto;

import java.time.Instant;
import java.time.LocalDate;

public record UserProfileDto(
    Long id,
    String fullName,
    String username,
    String email,
    String phone,
    String profilePictureUrl,
    String profileCoverUrl,
    LocalDate dateOfBirth,
    String country,
    String favoriteFormat,
    String bio,
    String accountRole,
    Instant createdAt
) {
}

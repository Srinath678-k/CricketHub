package com.crickethub.dto;

public record UserPreferenceDto(
    String preferredFormat,
    Long favoriteTournamentId,
    String preferredCountry,
    String dashboardLayout,
    String theme
) {
}

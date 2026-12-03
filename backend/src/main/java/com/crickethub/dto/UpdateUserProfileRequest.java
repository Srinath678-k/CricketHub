package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateUserProfileRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    String fullName,

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 40, message = "Username must be between 3 and 40 characters")
    String username,

    @Past(message = "Date of birth must be in the past")
    LocalDate dateOfBirth,

    @Size(max = 80, message = "Country cannot exceed 80 characters")
    String country,

    @Size(max = 20, message = "Favorite format cannot exceed 20 characters")
    String favoriteFormat,

    @Size(max = 500, message = "Bio cannot exceed 500 characters")
    String bio
) {
}

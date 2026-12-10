package com.crickethub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    String fullName,

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 40, message = "Username must be between 3 and 40 characters")
    @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "Username may only contain letters, numbers, dots, underscores, and hyphens")
    String username,

    @NotBlank(message = "Email address is required")
    @Email(message = "Please provide a valid email address")
    String email,

    @Size(max = 25)
    @Pattern(regexp = "^$|^[+]?[\\d\\s()-]{7,20}$", message = "Please provide a valid phone number")
    String phone,

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be at least 8 characters long")
    String password,

    @NotBlank(message = "Confirm password is required")
    String confirmPassword
) {
}

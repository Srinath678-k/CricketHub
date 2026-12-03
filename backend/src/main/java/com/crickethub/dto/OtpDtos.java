package com.crickethub.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class OtpDtos {

    private OtpDtos() {
    }

    public record RequestRegistrationOtpRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 40, message = "Username must be between 3 and 40 characters")
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "Username may only contain letters, numbers, dots, underscores, and hyphens")
        String username,

        String countryCode,
        String mobileNumber,
        String phone,

        @Email(message = "Please provide a valid email address")
        String email,

        @AssertTrue(message = "You must accept the terms and conditions")
        boolean termsAccepted
    ) {}

    public record VerifyRegistrationOtpRequest(
        String countryCode,
        String mobileNumber,
        String phone,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code")
        String otp
    ) {}

    public record RequestLoginOtpRequest(
        String countryCode,
        String mobileNumber,
        String phone
    ) {}

    public record VerifyLoginOtpRequest(
        String countryCode,
        String mobileNumber,
        String phone,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code")
        String otp
    ) {}

    public record RequestMigrationOtpRequest(
        @NotBlank(message = "Existing account email is required")
        @Email(message = "Please provide a valid email address")
        String email,

        @NotBlank(message = "Existing account password is required")
        String password,

        String countryCode,
        String mobileNumber,
        String phone
    ) {}

    public record VerifyMigrationOtpRequest(
        @NotBlank(message = "Existing account email is required")
        @Email(message = "Please provide a valid email address")
        String email,

        @NotBlank(message = "Existing account password is required")
        String password,

        String countryCode,
        String mobileNumber,
        String phone,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code")
        String otp
    ) {}

    public record OtpDispatchResponse(
        String message,
        String maskedPhone,
        String normalizedPhone,
        long expiresInSeconds,
        long resendCooldownSeconds,
        boolean devMode,
        String developmentOtp
    ) {}
}

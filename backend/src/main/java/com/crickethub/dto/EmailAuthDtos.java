package com.crickethub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EmailAuthDtos {

    public record VerifyEmailRequest(
        @NotBlank(message = "Verification token is required")
        String token
    ) {
    }

    public record EmailActionRequest(
        @NotBlank(message = "Email address is required")
        @Email(message = "Please provide a valid email address")
        String email
    ) {
    }

    public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required")
        String token,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters long")
        String newPassword,

        @NotBlank(message = "Confirm password is required")
        String confirmPassword
    ) {
    }

    public record EmailStatusResponse(
        boolean emailSent,
        boolean smtpConfigured,
        String message
    ) {
    }
}

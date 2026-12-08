package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AdminUserUpdateDtos {

    private AdminUserUpdateDtos() {
    }

    public record UpdateUserStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
    ) {
    }

    public record UpdateUserRoleRequest(
        @NotBlank(message = "Role is required")
        String role
    ) {
    }
}

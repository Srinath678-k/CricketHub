package com.crickethub.dto;

public record UserSummaryDto(
    Long id,
    String fullName,
    String username,
    String email,
    String location,
    String accountRole,
    boolean active,
    String profilePictureUrl
) {
    public UserSummaryDto(
        Long id,
        String fullName,
        String username,
        String email,
        String location,
        String accountRole,
        boolean active
    ) {
        this(id, fullName, username, email, location, accountRole, active, null);
    }
}

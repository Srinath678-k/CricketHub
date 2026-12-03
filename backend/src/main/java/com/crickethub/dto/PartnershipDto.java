package com.crickethub.dto;

public record PartnershipDto(
    Integer wicketNumber,
    String batter1Name,
    String batter2Name,
    Integer runs,
    Integer balls,
    Integer extras
) {
}

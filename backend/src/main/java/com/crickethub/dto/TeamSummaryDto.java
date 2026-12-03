package com.crickethub.dto;

import java.util.List;

public record TeamSummaryDto(
    Long id,
    String name,
    String shortCode,
    String logoUrl,
    String country,
    String location,
    String coachName,
    String captainName,
    Long captainId,
    String homeGround,
    String format,
    String category,
    Integer maxCapacity,
    String description,
    List<PlayerSummaryDto> players
) {
}

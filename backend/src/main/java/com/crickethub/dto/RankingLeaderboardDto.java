package com.crickethub.dto;

import java.util.List;

public record RankingLeaderboardDto<T>(
    String category,
    String format,
    String sortBy,
    String qualificationRule,
    String methodology,
    int page,
    int size,
    long totalElements,
    int totalPages,
    List<T> items
) {
}

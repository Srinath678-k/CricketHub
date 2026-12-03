package com.crickethub.dto;

import java.util.List;

public record OverSummaryDto(
    Integer overNumber,
    String bowlerName,
    Integer runsInOver,
    Integer wicketsInOver,
    Integer cumulativeRuns,
    Integer cumulativeWickets,
    List<String> balls
) {
}

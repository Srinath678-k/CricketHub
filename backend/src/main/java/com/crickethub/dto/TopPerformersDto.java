package com.crickethub.dto;

import java.util.List;

public record TopPerformersDto(
    List<BattingRankingRowDto> topBatters,
    List<BowlingRankingRowDto> topBowlers,
    List<AllRounderRankingRowDto> bestAllRounders,
    List<BattingRankingRowDto> highestIndividualScores,
    List<BowlingRankingRowDto> bestBowlingPerformances,
    List<BattingRankingRowDto> mostSixes
) {
}

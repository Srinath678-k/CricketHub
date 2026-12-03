package com.crickethub.dto;

import java.util.List;

public record LiveScoreDto(
    Long matchId,
    String matchTitle,
    String matchFormat,
    String matchStatus,
    String resultSummary,
    Long activeInningsId,
    Integer inningsNumber,
    String inningsStatus,
    String battingTeamName,
    String bowlingTeamName,
    Integer totalRuns,
    Integer totalWickets,
    String oversCompleted,
    Integer oversLimit,
    Integer totalLegalBalls,
    double currentRunRate,
    Integer targetRuns,
    Double requiredRunRate,
    Integer wides,
    Integer noBalls,
    Integer byes,
    Integer legByes,
    Integer totalExtras,
    String strikerName,
    Integer strikerRuns,
    Integer strikerBalls,
    String nonStrikerName,
    Integer nonStrikerRuns,
    Integer nonStrikerBalls,
    String currentBowlerName,
    Integer currentBowlerWickets,
    Integer currentBowlerRuns,
    String currentBowlerOvers,
    Integer lastSequenceNumber,
    List<String> recentBalls,
    List<BallDeliveryDto> recentCommentary
) {
}

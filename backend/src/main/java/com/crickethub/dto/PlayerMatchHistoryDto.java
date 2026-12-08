package com.crickethub.dto;

import java.time.LocalDate;

public record PlayerMatchHistoryDto(
    Long matchId,
    String matchTitle,
    String format,
    LocalDate matchDate,
    String venue,
    String tournamentName,
    Integer runsScored,
    Integer ballsFaced,
    boolean out,
    String dismissalText,
    String opponentName,
    String bowlingOvers,
    Integer wicketsTaken,
    Integer runsConceded,
    boolean fieldingAvailable,
    String matchStatus,
    String resultSummary
) {
    public PlayerMatchHistoryDto(
        Long matchId,
        String matchTitle,
        String format,
        LocalDate matchDate,
        String venue,
        String tournamentName,
        Integer runsScored,
        Integer ballsFaced,
        boolean out,
        String bowlingOvers,
        Integer wicketsTaken,
        Integer runsConceded,
        String matchStatus,
        String resultSummary
    ) {
        this(
            matchId, matchTitle, format, matchDate, venue, tournamentName,
            runsScored, ballsFaced, out, out ? "Out" : "Not out", null,
            bowlingOvers, wicketsTaken, runsConceded, false, matchStatus, resultSummary
        );
    }
}

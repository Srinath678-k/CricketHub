package com.crickethub.dto;

import java.util.List;

public record PointsTableDto(
    Long tournamentId,
    String tournamentName,
    String tournamentType,
    int winPoints,
    int tiePoints,
    int noResultPoints,
    int lossPoints,
    int qualifiersCount,
    String tieBreakerRule,
    boolean excludeNoResultFromNrr,
    List<StandingRowDto> standings
) {
    public record StandingRowDto(
        int position,
        Long teamId,
        String teamName,
        String shortCode,
        int played,
        int won,
        int lost,
        int tied,
        int noResult,
        int points,
        double nrr,
        String nrrFormatted,
        int runsScored,
        double oversFaced,
        int runsConceded,
        double oversBowled,
        String qualificationStatus,
        Integer previousPosition,
        Integer positionMovement
    ) {}
}

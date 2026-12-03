package com.crickethub.service;

import com.crickethub.dto.BattingRankingRowDto;
import com.crickethub.dto.BowlingRankingRowDto;
import com.crickethub.dto.TopPerformersDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TopPerformersService {

    private final BattingRankingService battingRankingService;
    private final BowlingRankingService bowlingRankingService;
    private final AllRounderRankingService allRounderRankingService;

    public TopPerformersService(
        BattingRankingService battingRankingService,
        BowlingRankingService bowlingRankingService,
        AllRounderRankingService allRounderRankingService
    ) {
        this.battingRankingService = battingRankingService;
        this.bowlingRankingService = bowlingRankingService;
        this.allRounderRankingService = allRounderRankingService;
    }

    public TopPerformersDto getTopPerformers(String format, Long tournamentId, String season) {
        List<BattingRankingRowDto> allBatters = battingRankingService
            .getBattingRankings(format, tournamentId, season, null, null, null, null, "runs", false, 0, 50)
            .items();

        List<BowlingRankingRowDto> allBowlers = bowlingRankingService
            .getBowlingRankings(format, tournamentId, season, null, null, null, null, "wickets", false, 0, 50)
            .items();

        var bestAllRounders = allRounderRankingService
            .getAllRounderRankings(format, tournamentId, season, null, null, null, null, 0, 5)
            .items();

        List<BattingRankingRowDto> highestScores = allBatters.stream()
            .sorted(Comparator.comparingInt((BattingRankingRowDto b) -> parseScore(b.highestScore())).reversed())
            .limit(5)
            .toList();

        List<BowlingRankingRowDto> bestBowling = allBowlers.stream()
            .sorted(Comparator.comparingInt((BowlingRankingRowDto b) -> parseWickets(b.bestFigures())).reversed()
                .thenComparingInt(b -> parseRuns(b.bestFigures())))
            .limit(5)
            .toList();

        List<BattingRankingRowDto> mostSixes = allBatters.stream()
            .sorted(Comparator.comparingLong(BattingRankingRowDto::sixes).reversed())
            .limit(5)
            .toList();

        return new TopPerformersDto(
            allBatters.stream().limit(5).toList(),
            allBowlers.stream().limit(5).toList(),
            bestAllRounders,
            highestScores,
            bestBowling,
            mostSixes
        );
    }

    private int parseScore(String hs) {
        if (hs == null || hs.isBlank()) return 0;
        try { return Integer.parseInt(hs.replace("*", "").trim()); } catch (NumberFormatException e) { return 0; }
    }

    private int parseWickets(String fig) {
        if (fig == null || !fig.contains("/")) return 0;
        try { return Integer.parseInt(fig.split("/")[0].trim()); } catch (NumberFormatException e) { return 0; }
    }

    private int parseRuns(String fig) {
        if (fig == null || !fig.contains("/")) return Integer.MAX_VALUE;
        try { return Integer.parseInt(fig.split("/")[1].trim()); } catch (NumberFormatException e) { return Integer.MAX_VALUE; }
    }
}

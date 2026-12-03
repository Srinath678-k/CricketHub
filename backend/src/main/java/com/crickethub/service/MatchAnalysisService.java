package com.crickethub.service;

import com.crickethub.dto.MatchAnalysisDto;
import com.crickethub.dto.MatchScorecardDto;
import com.crickethub.dto.ScorecardDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MatchAnalysisService {

    private final ScorecardService scorecardService;

    public MatchAnalysisService(ScorecardService scorecardService) {
        this.scorecardService = scorecardService;
    }

    public MatchAnalysisDto getMatchAnalysis(Long matchId) {
        MatchScorecardDto full = scorecardService.getMatchScorecard(matchId);

        List<MatchAnalysisDto.InningsAnalysisDto> inningsAnalyses = full.innings().stream()
            .map(detail -> {
                ScorecardDto sc = detail.scorecard();
                int balls = parseOversToBalls(sc.oversCompleted());
                double runRate = balls > 0
                    ? Math.round(((sc.totalRuns() * 6.0) / balls) * 100.0) / 100.0
                    : 0.0;

                List<ScorecardDto.BatterRowDto> topBatters = sc.batting().stream()
                    .sorted(Comparator.comparingInt(ScorecardDto.BatterRowDto::runs).reversed())
                    .limit(4)
                    .toList();

                List<ScorecardDto.BowlerRowDto> topBowlers = sc.bowling().stream()
                    .sorted(Comparator.comparingInt(ScorecardDto.BowlerRowDto::wicketsTaken).reversed()
                        .thenComparingInt(ScorecardDto.BowlerRowDto::runsConceded))
                    .limit(4)
                    .toList();

                return new MatchAnalysisDto.InningsAnalysisDto(
                    sc.inningsNumber(),
                    sc.battingTeamName(),
                    sc.totalRuns(),
                    sc.totalWickets(),
                    sc.oversCompleted(),
                    runRate,
                    detail.powerplayRuns(),
                    detail.powerplayWickets(),
                    sc.wides(),
                    sc.noBalls(),
                    sc.byes(),
                    sc.legByes(),
                    sc.totalExtras(),
                    detail.overSummary(),
                    detail.partnerships(),
                    topBatters,
                    topBowlers
                );
            })
            .toList();

        return new MatchAnalysisDto(
            full.matchId(),
            full.matchTitle(),
            full.format(),
            full.status(),
            full.resultSummary(),
            inningsAnalyses
        );
    }

    private int parseOversToBalls(String overs) {
        if (overs == null || overs.isBlank()) return 0;
        String[] parts = overs.split("\\.");
        int w = Integer.parseInt(parts[0]);
        int b = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        return w * 6 + b;
    }
}

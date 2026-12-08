package com.crickethub.service;

import com.crickethub.dto.BattingStatsDto;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BattingStatisticsService {

    private final PlayerInningsStatsRepository statsRepository;

    public BattingStatisticsService(PlayerInningsStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public BattingStatsDto computeBattingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        return computeBattingStats(playerId, format, season, tournamentId, null, null);
    }

    public BattingStatsDto computeBattingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        return computeBattingStats(playerId, format, season, tournamentId, startDate, endDate, false);
    }

    public BattingStatsDto computeBattingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate,
        boolean completedOnly
    ) {
        List<PlayerInningsStats> rows = completedOnly
            ? statsRepository.findCompletedByPlayer(
                playerId, normalize(format), normalize(season), tournamentId, startDate, endDate)
            : statsRepository.findActiveOrCompletedByPlayer(
                playerId, normalize(format), normalize(season), tournamentId, startDate, endDate);
        return computeFromRows(rows);
    }

    public BattingStatsDto computeFromRows(List<PlayerInningsStats> rows) {

        Set<Long> matchIds = new HashSet<>();
        long inningsPlayed = 0;
        long totalRuns = 0;
        long ballsFaced = 0;
        long fours = 0;
        long sixes = 0;
        long halfCenturies = 0;
        long centuries = 0;
        long notOuts = 0;
        long ducks = 0;
        long dismissals = 0;

        int bestRuns = 0;
        boolean bestNotOut = false;

        for (PlayerInningsStats s : rows) {
            matchIds.add(s.getInnings().getMatch().getId());

            boolean batted = s.getBattingOrder() != null || s.getBallsFaced() > 0 || s.isOut();
            if (!batted) continue;

            inningsPlayed++;
            int runs = s.getRuns();
            totalRuns += runs;
            ballsFaced += s.getBallsFaced();
            fours += s.getFours();
            sixes += s.getSixes();

            if (s.isOut()) {
                dismissals++;
                if (runs == 0) ducks++;
            } else {
                notOuts++;
            }

            if (runs >= 100) {
                centuries++;
            } else if (runs >= 50) {
                halfCenturies++;
            }

            if (runs > bestRuns || (runs == bestRuns && !s.isOut() && bestNotOut == false && inningsPlayed == 1)
                || (runs == bestRuns && !s.isOut())) {
                bestRuns = runs;
                bestNotOut = !s.isOut();
            }
        }

        double battingAverage = dismissals > 0
            ? Math.round(((double) totalRuns / dismissals) * 100.0) / 100.0
            : 0.0;

        double strikeRate = ballsFaced > 0
            ? Math.round(((totalRuns * 100.0) / ballsFaced) * 10.0) / 10.0
            : 0.0;

        String highestScore = inningsPlayed == 0
            ? "0"
            : bestRuns + (bestNotOut ? "*" : "");

        return new BattingStatsDto(
            matchIds.size(),
            inningsPlayed,
            totalRuns,
            highestScore,
            bestRuns,
            battingAverage,
            strikeRate,
            ballsFaced,
            fours,
            sixes,
            halfCenturies,
            centuries,
            notOuts,
            ducks
        );
    }

    private String normalize(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}

package com.crickethub.service;

import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BowlingStatisticsService {

    private final PlayerInningsStatsRepository statsRepository;

    public BowlingStatisticsService(PlayerInningsStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public BowlingStatsDto computeBowlingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        List<PlayerInningsStats> rows = statsRepository.findFilteredByPlayer(
            playerId, normalize(format), normalize(season), tournamentId
        );

        Set<Long> matchIds = new HashSet<>();
        Map<Long, Integer> matchWickets = new HashMap<>();

        long inningsBowled = 0;
        long totalLegalBalls = 0;
        long maidens = 0;
        long runsConceded = 0;
        long wickets = 0;
        long fiveWicketHauls = 0;

        int bestWickets = -1;
        int bestRuns = Integer.MAX_VALUE;

        for (PlayerInningsStats s : rows) {
            Long matchId = s.getInnings().getMatch().getId();
            matchIds.add(matchId);

            if (s.getBallsBowled() <= 0) continue;

            inningsBowled++;
            totalLegalBalls += s.getBallsBowled();
            maidens += s.getMaidens();
            runsConceded += s.getRunsConceded();
            int w = s.getWicketsTaken();
            wickets += w;

            if (w >= 5) fiveWicketHauls++;
            matchWickets.merge(matchId, w, Integer::sum);

            if (w > bestWickets || (w == bestWickets && s.getRunsConceded() < bestRuns)) {
                bestWickets = w;
                bestRuns = s.getRunsConceded();
            }
        }

        long tenWicketHauls = matchWickets.values().stream().filter(w -> w >= 10).count();

        double bowlingAverage = wickets > 0
            ? Math.round(((double) runsConceded / wickets) * 100.0) / 100.0
            : 0.0;

        double economyRate = totalLegalBalls > 0
            ? Math.round(((runsConceded * 6.0) / totalLegalBalls) * 100.0) / 100.0
            : 0.0;

        double bowlingStrikeRate = wickets > 0
            ? Math.round(((double) totalLegalBalls / wickets) * 100.0) / 100.0
            : 0.0;

        String oversBowled = (totalLegalBalls / 6) + "." + (totalLegalBalls % 6);
        String bestBowling = bestWickets < 0 ? "0/0" : bestWickets + "/" + bestRuns;

        return new BowlingStatsDto(
            matchIds.size(),
            inningsBowled,
            oversBowled,
            totalLegalBalls,
            maidens,
            runsConceded,
            wickets,
            bowlingAverage,
            economyRate,
            bowlingStrikeRate,
            bestBowling,
            fiveWicketHauls,
            tenWicketHauls
        );
    }

    private String normalize(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}

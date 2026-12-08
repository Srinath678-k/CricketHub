package com.crickethub.service;

import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.BallDeliveryRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BowlingStatisticsService {

    private final PlayerInningsStatsRepository statsRepository;
    private final BallDeliveryRepository deliveryRepository;

    public BowlingStatisticsService(
        PlayerInningsStatsRepository statsRepository,
        BallDeliveryRepository deliveryRepository
    ) {
        this.statsRepository = statsRepository;
        this.deliveryRepository = deliveryRepository;
    }

    public BowlingStatsDto computeBowlingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        return computeBowlingStats(playerId, format, season, tournamentId, null, null);
    }

    public BowlingStatsDto computeBowlingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        return computeBowlingStats(playerId, format, season, tournamentId, startDate, endDate, false);
    }

    public BowlingStatsDto computeBowlingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate,
        boolean completedOnly
    ) {
        String normFormat = normalize(format);
        String normSeason = normalize(season);
        List<PlayerInningsStats> rows = completedOnly
            ? statsRepository.findCompletedByPlayer(
                playerId, normFormat, normSeason, tournamentId, startDate, endDate)
            : statsRepository.findActiveOrCompletedByPlayer(
                playerId, normFormat, normSeason, tournamentId, startDate, endDate);
        long[] extras = fetchBowlerExtras(playerId, normFormat, normSeason, tournamentId, startDate, endDate);
        return computeFromRows(rows, extras[0], extras[1]);
    }

    public long[] fetchBowlerExtras(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        Object[] result = deliveryRepository.sumBowlerExtras(
            playerId, normalize(format), normalize(season), tournamentId, startDate, endDate
        );
        if (result == null || result.length == 0) {
            return new long[]{0L, 0L};
        }
        // Hibernate/Spring Data JPA wraps a single-row multi-select as Object[] inside Object[]
        Object[] row = (result[0] instanceof Object[] nested) ? nested : result;
        if (row.length < 2) {
            return new long[]{0L, 0L};
        }
        long wides = row[0] instanceof Number n ? n.longValue() : 0L;
        long noBalls = row[1] instanceof Number n ? n.longValue() : 0L;
        return new long[]{wides, noBalls};
    }

    public BowlingStatsDto computeFromRows(List<PlayerInningsStats> rows, long wides, long noBalls) {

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
            tenWicketHauls,
            wides,
            noBalls
        );
    }

    private String normalize(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}

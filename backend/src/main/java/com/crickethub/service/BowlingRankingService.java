package com.crickethub.service;

import com.crickethub.dto.BowlingRankingRowDto;
import com.crickethub.dto.RankingLeaderboardDto;
import com.crickethub.entity.Player;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BowlingRankingService {

    private final PlayerInningsStatsRepository statsRepository;

    public BowlingRankingService(PlayerInningsStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public RankingLeaderboardDto<BowlingRankingRowDto> getBowlingRankings(
        String format,
        Long tournamentId,
        String season,
        String country,
        Long teamId,
        LocalDate startDate,
        LocalDate endDate,
        String sortBy,
        boolean qualifiedOnly,
        int page,
        int size
    ) {
        List<PlayerInningsStats> rows = statsRepository.findCompletedMatchStats(
            norm(format), tournamentId, norm(season), norm(country), teamId, startDate, endDate
        );

        Map<Long, Aggregator> byPlayer = new HashMap<>();
        for (PlayerInningsStats s : rows) {
            if (s.getBallsBowled() <= 0) continue;

            Player p = s.getPlayer();
            Aggregator agg = byPlayer.computeIfAbsent(p.getId(), k -> new Aggregator(p));
            agg.matchIds.add(s.getInnings().getMatch().getId());
            agg.inningsBowled++;
            agg.legalBalls += s.getBallsBowled();
            agg.runsConceded += s.getRunsConceded();
            int w = s.getWicketsTaken();
            agg.wickets += w;
            if (w >= 5) agg.fiveWickets++;
            if (w > agg.bestWickets || (w == agg.bestWickets && s.getRunsConceded() < agg.bestRuns)) {
                agg.bestWickets = w;
                agg.bestRuns = s.getRunsConceded();
            }
        }

        String metric = sortBy != null ? sortBy : "wickets";
        boolean requiresOversMin = qualifiedOnly &&
            ("average".equalsIgnoreCase(metric) || "economy".equalsIgnoreCase(metric) || "strikeRate".equalsIgnoreCase(metric));

        List<BowlingRankingRowDto> list = new ArrayList<>();
        for (Aggregator a : byPlayer.values()) {
            if (requiresOversMin && a.legalBalls < 12) continue; // Minimum 2 overs (12 legal balls)

            double avg = a.wickets > 0 ? round2((double) a.runsConceded / a.wickets) : 999.99;
            double econ = a.legalBalls > 0 ? round2((a.runsConceded * 6.0) / a.legalBalls) : 999.99;
            double sr = a.wickets > 0 ? round2((double) a.legalBalls / a.wickets) : 999.99;
            String overs = (a.legalBalls / 6) + "." + (a.legalBalls % 6);
            String best = a.bestWickets < 0 ? "0/0" : a.bestWickets + "/" + a.bestRuns;

            list.add(new BowlingRankingRowDto(
                0,
                a.player.getId(),
                a.player.getFullName(),
                a.player.getAvatarUrl(),
                a.player.getNationality(),
                a.player.getCurrentTeam() != null ? a.player.getCurrentTeam().getName() : null,
                a.matchIds.size(),
                a.inningsBowled,
                overs,
                a.wickets,
                a.runsConceded,
                a.wickets > 0 ? avg : 0.0,
                a.legalBalls > 0 ? econ : 0.0,
                a.wickets > 0 ? sr : 0.0,
                a.fiveWickets,
                best
            ));
        }

        Comparator<BowlingRankingRowDto> comparator = switch (metric) {
            case "average" -> Comparator.comparingDouble((BowlingRankingRowDto r) -> r.wickets() > 0 ? r.average() : Double.MAX_VALUE);
            case "economy" -> Comparator.comparingDouble(BowlingRankingRowDto::economy);
            case "strikeRate" -> Comparator.comparingDouble((BowlingRankingRowDto r) -> r.wickets() > 0 ? r.strikeRate() : Double.MAX_VALUE);
            case "fiveWicketHauls" -> Comparator.comparingLong(BowlingRankingRowDto::fiveWicketHauls).reversed();
            default -> Comparator.comparingLong(BowlingRankingRowDto::wickets).reversed();
        };

        list.sort(comparator.thenComparing(BowlingRankingRowDto::economy));

        List<BowlingRankingRowDto> ranked = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            BowlingRankingRowDto r = list.get(i);
            ranked.add(new BowlingRankingRowDto(
                i + 1, r.playerId(), r.playerName(), r.profileImageUrl(), r.nationality(), r.teamName(),
                r.matches(), r.inningsBowled(), r.oversBowled(), r.wickets(), r.runsConceded(),
                r.average(), r.economy(), r.strikeRate(), r.fiveWicketHauls(), r.bestFigures()
            ));
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        int fromIndex = Math.min(safePage * safeSize, ranked.size());
        int toIndex = Math.min(fromIndex + safeSize, ranked.size());
        int totalPages = (int) Math.ceil((double) ranked.size() / safeSize);

        String qualRule = requiresOversMin
            ? "Minimum 2 overs (12 legal balls) bowled required for Bowling Average, Economy, and Strike Rate rankings."
            : "Includes all bowlers with at least 1 legal delivery bowled in completed matches.";

        return new RankingLeaderboardDto<>(
            "BOWLING",
            format != null && !format.isBlank() ? format.toUpperCase() : "OVERALL",
            metric,
            qualRule,
            "Calculated from legal deliveries bowled in completed matches. Economy = (Runs × 6) / Legal Balls.",
            safePage,
            safeSize,
            ranked.size(),
            totalPages,
            ranked.subList(fromIndex, toIndex)
        );
    }

    private String norm(String v) { return (v == null || v.isBlank()) ? null : v.trim(); }
    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    private static class Aggregator {
        final Player player;
        final Set<Long> matchIds = new HashSet<>();
        long inningsBowled = 0, legalBalls = 0, runsConceded = 0, wickets = 0, fiveWickets = 0;
        int bestWickets = -1, bestRuns = Integer.MAX_VALUE;
        Aggregator(Player player) { this.player = player; }
    }
}

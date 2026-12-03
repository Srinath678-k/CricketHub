package com.crickethub.service;

import com.crickethub.dto.BattingRankingRowDto;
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
public class BattingRankingService {

    private final PlayerInningsStatsRepository statsRepository;

    public BattingRankingService(PlayerInningsStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public RankingLeaderboardDto<BattingRankingRowDto> getBattingRankings(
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
            boolean batted = s.getBattingOrder() != null || s.getBallsFaced() > 0 || s.isOut();
            if (!batted) continue;

            Player p = s.getPlayer();
            Aggregator agg = byPlayer.computeIfAbsent(p.getId(), k -> new Aggregator(p));
            agg.matchIds.add(s.getInnings().getMatch().getId());
            agg.innings++;
            int r = s.getRuns();
            agg.runs += r;
            agg.balls += s.getBallsFaced();
            agg.fours += s.getFours();
            agg.sixes += s.getSixes();
            if (s.isOut()) agg.dismissals++;
            if (r >= 100) agg.centuries++;
            else if (r >= 50) agg.halfCenturies++;
            if (r > agg.bestRuns || (r == agg.bestRuns && !s.isOut())) {
                agg.bestRuns = r;
                agg.bestNotOut = !s.isOut();
            }
        }

        String metric = sortBy != null ? sortBy : "runs";
        boolean requiresInningsMin = qualifiedOnly && ("average".equalsIgnoreCase(metric) || "strikeRate".equalsIgnoreCase(metric));

        List<BattingRankingRowDto> list = new ArrayList<>();
        for (Aggregator a : byPlayer.values()) {
            if (requiresInningsMin && a.innings < 2) continue;

            double avg = a.dismissals > 0 ? round2((double) a.runs / a.dismissals) : 0.0;
            double sr = a.balls > 0 ? round1((a.runs * 100.0) / a.balls) : 0.0;

            list.add(new BattingRankingRowDto(
                0,
                a.player.getId(),
                a.player.getFullName(),
                a.player.getAvatarUrl(),
                a.player.getNationality(),
                a.player.getCurrentTeam() != null ? a.player.getCurrentTeam().getName() : null,
                a.matchIds.size(),
                a.innings,
                a.runs,
                avg,
                sr,
                a.bestRuns + (a.bestNotOut ? "*" : ""),
                a.centuries,
                a.halfCenturies,
                a.fours,
                a.sixes
            ));
        }

        Comparator<BattingRankingRowDto> comparator = switch (metric) {
            case "average" -> Comparator.comparingDouble(BattingRankingRowDto::average).reversed();
            case "strikeRate" -> Comparator.comparingDouble(BattingRankingRowDto::strikeRate).reversed();
            case "centuries" -> Comparator.comparingLong(BattingRankingRowDto::centuries).reversed();
            case "halfCenturies" -> Comparator.comparingLong(BattingRankingRowDto::halfCenturies).reversed();
            case "fours" -> Comparator.comparingLong(BattingRankingRowDto::fours).reversed();
            case "sixes" -> Comparator.comparingLong(BattingRankingRowDto::sixes).reversed();
            default -> Comparator.comparingLong(BattingRankingRowDto::runs).reversed();
        };

        list.sort(comparator.thenComparing(BattingRankingRowDto::runs, Comparator.reverseOrder()));

        List<BattingRankingRowDto> ranked = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            BattingRankingRowDto r = list.get(i);
            ranked.add(new BattingRankingRowDto(
                i + 1, r.playerId(), r.playerName(), r.profileImageUrl(), r.nationality(), r.teamName(),
                r.matches(), r.innings(), r.runs(), r.average(), r.strikeRate(),
                r.highestScore(), r.centuries(), r.halfCenturies(), r.fours(), r.sixes()
            ));
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        int fromIndex = Math.min(safePage * safeSize, ranked.size());
        int toIndex = Math.min(fromIndex + safeSize, ranked.size());
        int totalPages = (int) Math.ceil((double) ranked.size() / safeSize);

        String qualRule = requiresInningsMin
            ? "Minimum 2 completed innings required for Batting Average and Strike Rate rankings."
            : "Includes all players with at least 1 recorded innings in completed matches.";

        return new RankingLeaderboardDto<>(
            "BATTING",
            format != null && !format.isBlank() ? format.toUpperCase() : "OVERALL",
            metric,
            qualRule,
            "Calculated from completed match innings in MySQL. Average = Runs / Dismissals; Strike Rate = (Runs / Balls) × 100.",
            safePage,
            safeSize,
            ranked.size(),
            totalPages,
            ranked.subList(fromIndex, toIndex)
        );
    }

    private String norm(String v) { return (v == null || v.isBlank()) ? null : v.trim(); }
    private double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    private static class Aggregator {
        final Player player;
        final Set<Long> matchIds = new HashSet<>();
        long innings = 0, runs = 0, balls = 0, fours = 0, sixes = 0, dismissals = 0, centuries = 0, halfCenturies = 0;
        int bestRuns = 0;
        boolean bestNotOut = false;
        Aggregator(Player player) { this.player = player; }
    }
}

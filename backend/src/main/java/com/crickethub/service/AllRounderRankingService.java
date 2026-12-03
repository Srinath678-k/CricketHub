package com.crickethub.service;

import com.crickethub.dto.AllRounderRankingRowDto;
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
public class AllRounderRankingService {

    private final PlayerInningsStatsRepository statsRepository;

    public AllRounderRankingService(PlayerInningsStatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public RankingLeaderboardDto<AllRounderRankingRowDto> getAllRounderRankings(
        String format,
        Long tournamentId,
        String season,
        String country,
        Long teamId,
        LocalDate startDate,
        LocalDate endDate,
        int page,
        int size
    ) {
        List<PlayerInningsStats> rows = statsRepository.findCompletedMatchStats(
            norm(format), tournamentId, norm(season), norm(country), teamId, startDate, endDate
        );

        Map<Long, Aggregator> byPlayer = new HashMap<>();
        for (PlayerInningsStats s : rows) {
            Player p = s.getPlayer();
            Aggregator agg = byPlayer.computeIfAbsent(p.getId(), k -> new Aggregator(p));
            agg.matchIds.add(s.getInnings().getMatch().getId());
            agg.runs += s.getRuns();
            if (s.isOut()) agg.dismissals++;
            agg.legalBalls += s.getBallsBowled();
            agg.runsConceded += s.getRunsConceded();
            agg.wickets += s.getWicketsTaken();
        }

        List<AllRounderRankingRowDto> list = new ArrayList<>();
        for (Aggregator a : byPlayer.values()) {
            // Must contribute with both bat and ball to qualify as an All-Rounder
            if (a.runs < 1 || a.wickets < 1) continue;

            double batAvg = a.dismissals > 0 ? round2((double) a.runs / a.dismissals) : a.runs;
            double econ = a.legalBalls > 0 ? round2((a.runsConceded * 6.0) / a.legalBalls) : 0.0;
            double combinedRating = round2(a.runs + (a.wickets * 20.0));

            list.add(new AllRounderRankingRowDto(
                0,
                a.player.getId(),
                a.player.getFullName(),
                a.player.getAvatarUrl(),
                a.player.getNationality(),
                a.player.getCurrentTeam() != null ? a.player.getCurrentTeam().getName() : null,
                a.matchIds.size(),
                a.runs,
                a.wickets,
                batAvg,
                econ,
                combinedRating
            ));
        }

        list.sort(Comparator.comparingDouble(AllRounderRankingRowDto::combinedRating).reversed());

        List<AllRounderRankingRowDto> ranked = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            AllRounderRankingRowDto r = list.get(i);
            ranked.add(new AllRounderRankingRowDto(
                i + 1, r.playerId(), r.playerName(), r.profileImageUrl(), r.nationality(), r.teamName(),
                r.matches(), r.runs(), r.wickets(), r.battingAverage(), r.bowlingEconomy(), r.combinedRating()
            ));
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        int fromIndex = Math.min(safePage * safeSize, ranked.size());
        int toIndex = Math.min(fromIndex + safeSize, ranked.size());
        int totalPages = (int) Math.ceil((double) ranked.size() / safeSize);

        return new RankingLeaderboardDto<>(
            "ALL_ROUNDER",
            format != null && !format.isBlank() ? format.toUpperCase() : "OVERALL",
            "combinedRating",
            "Players must have scored at least 1 run and taken at least 1 wicket in completed matches.",
            "Combined Rating = Total Runs + (Wickets × 20).",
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
        long runs = 0, dismissals = 0, legalBalls = 0, runsConceded = 0, wickets = 0;
        Aggregator(Player player) { this.player = player; }
    }
}

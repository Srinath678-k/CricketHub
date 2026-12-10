package com.crickethub.service;

import com.crickethub.dto.AllRounderRankingRowDto;
import com.crickethub.dto.BattingRankingRowDto;
import com.crickethub.dto.BowlingRankingRowDto;
import com.crickethub.dto.PlayerComparisonDto;
import com.crickethub.dto.RankingLeaderboardDto;
import com.crickethub.dto.TopPerformersDto;
import com.crickethub.entity.Player;
import com.crickethub.entity.PlayerRankingSnapshot;
import com.crickethub.repository.PlayerRankingSnapshotRepository;
import com.crickethub.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RankingService {

    private final BattingRankingService battingRankingService;
    private final BowlingRankingService bowlingRankingService;
    private final AllRounderRankingService allRounderRankingService;
    private final TopPerformersService topPerformersService;
    private final PlayerRankingSnapshotRepository snapshotRepository;
    private final PlayerRepository playerRepository;

    private static final int MAX_CACHE_ENTRIES = 100;
    private final Map<String, Object> cache = new ConcurrentHashMap<>();

    public RankingService(
        BattingRankingService battingRankingService,
        BowlingRankingService bowlingRankingService,
        AllRounderRankingService allRounderRankingService,
        TopPerformersService topPerformersService,
        PlayerRankingSnapshotRepository snapshotRepository,
        PlayerRepository playerRepository
    ) {
        this.battingRankingService = battingRankingService;
        this.bowlingRankingService = bowlingRankingService;
        this.allRounderRankingService = allRounderRankingService;
        this.topPerformersService = topPerformersService;
        this.snapshotRepository = snapshotRepository;
        this.playerRepository = playerRepository;
    }

    @SuppressWarnings("unchecked")
    public RankingLeaderboardDto<BattingRankingRowDto> getBattingRankings(
        String format, Long tournamentId, String season, String country, Long teamId,
        LocalDate startDate, LocalDate endDate, String sortBy, boolean qualifiedOnly, int page, int size
    ) {
        String key = "BAT:" + format + ":" + tournamentId + ":" + season + ":" + country + ":" + teamId + ":" + startDate + ":" + endDate + ":" + sortBy + ":" + qualifiedOnly + ":" + page + ":" + size;
        if (cache.size() >= MAX_CACHE_ENTRIES) {
            cache.clear();
        }
        return (RankingLeaderboardDto<BattingRankingRowDto>) cache.computeIfAbsent(key, k ->
            battingRankingService.getBattingRankings(format, tournamentId, season, country, teamId, startDate, endDate, sortBy, qualifiedOnly, page, size)
        );
    }

    @SuppressWarnings("unchecked")
    public RankingLeaderboardDto<BowlingRankingRowDto> getBowlingRankings(
        String format, Long tournamentId, String season, String country, Long teamId,
        LocalDate startDate, LocalDate endDate, String sortBy, boolean qualifiedOnly, int page, int size
    ) {
        String key = "BOWL:" + format + ":" + tournamentId + ":" + season + ":" + country + ":" + teamId + ":" + startDate + ":" + endDate + ":" + sortBy + ":" + qualifiedOnly + ":" + page + ":" + size;
        return (RankingLeaderboardDto<BowlingRankingRowDto>) cache.computeIfAbsent(key, k ->
            bowlingRankingService.getBowlingRankings(format, tournamentId, season, country, teamId, startDate, endDate, sortBy, qualifiedOnly, page, size)
        );
    }

    @SuppressWarnings("unchecked")
    public RankingLeaderboardDto<AllRounderRankingRowDto> getAllRounderRankings(
        String format, Long tournamentId, String season, String country, Long teamId,
        LocalDate startDate, LocalDate endDate, int page, int size
    ) {
        String key = "AR:" + format + ":" + tournamentId + ":" + season + ":" + country + ":" + teamId + ":" + startDate + ":" + endDate + ":" + page + ":" + size;
        return (RankingLeaderboardDto<AllRounderRankingRowDto>) cache.computeIfAbsent(key, k ->
            allRounderRankingService.getAllRounderRankings(format, tournamentId, season, country, teamId, startDate, endDate, page, size)
        );
    }

    public TopPerformersDto getTopPerformers(String format, Long tournamentId, String season) {
        String key = "TOP:" + format + ":" + tournamentId + ":" + season;
        return (TopPerformersDto) cache.computeIfAbsent(key, k ->
            topPerformersService.getTopPerformers(format, tournamentId, season)
        );
    }

    public void evictCache() {
        cache.clear();
    }

    @Transactional
    public void refreshAndRecordSnapshots(String format) {
        evictCache();
        String fmt = (format != null && !format.isBlank()) ? format.toUpperCase() : "OVERALL";
        Instant now = Instant.now();

        var batBoard = battingRankingService.getBattingRankings(fmt, null, null, null, null, null, null, "runs", false, 0, 50);
        for (BattingRankingRowDto row : batBoard.items()) {
            playerRepository.findById(row.playerId()).ifPresent(p -> saveSnapshot(p, "BATTING", fmt, row.rank(), row.runs(), now));
        }

        var bowlBoard = bowlingRankingService.getBowlingRankings(fmt, null, null, null, null, null, null, "wickets", false, 0, 50);
        for (BowlingRankingRowDto row : bowlBoard.items()) {
            playerRepository.findById(row.playerId()).ifPresent(p -> saveSnapshot(p, "BOWLING", fmt, row.rank(), row.wickets() * 20.0, now));
        }

        var arBoard = allRounderRankingService.getAllRounderRankings(fmt, null, null, null, null, null, null, 0, 50);
        for (AllRounderRankingRowDto row : arBoard.items()) {
            playerRepository.findById(row.playerId()).ifPresent(p -> saveSnapshot(p, "ALL_ROUNDER", fmt, row.rank(), row.combinedRating(), now));
        }
    }

    private void saveSnapshot(Player player, String category, String format, int rank, double rating, Instant now) {
        PlayerRankingSnapshot snap = new PlayerRankingSnapshot();
        snap.setPlayer(player);
        snap.setCategory(category);
        snap.setFormat(format);
        snap.setRankPosition(rank);
        snap.setRatingPoints(rating);
        snap.setRecordedAt(now);
        snapshotRepository.save(snap);
    }

    @Transactional(readOnly = true)
    public PlayerComparisonDto.RankingHistoryDto getPlayerRankingHistory(Long playerId, String category, String format) {
        String cat = (category != null && !category.isBlank()) ? category.toUpperCase() : "BATTING";
        String fmt = (format != null && !format.isBlank()) ? format.toUpperCase() : "OVERALL";

        List<PlayerRankingSnapshot> snapshots =
            snapshotRepository.findByPlayerIdAndCategoryIgnoreCaseAndFormatIgnoreCaseOrderByRecordedAtAsc(playerId, cat, fmt);

        List<PlayerComparisonDto.SnapshotPoint> points = snapshots.stream()
            .map(s -> new PlayerComparisonDto.SnapshotPoint(s.getRankPosition(), s.getRatingPoints(), s.getRecordedAt()))
            .toList();

        Integer currentRank = points.isEmpty() ? null : points.get(points.size() - 1).rankPosition();
        Integer previousRank = points.size() >= 2 ? points.get(points.size() - 2).rankPosition() : null;
        Integer movement = (currentRank != null && previousRank != null) ? (previousRank - currentRank) : null;

        return new PlayerComparisonDto.RankingHistoryDto(
            playerId, cat, fmt, currentRank, previousRank, movement, points
        );
    }
}

package com.crickethub.service;

import com.crickethub.dto.BattingStatsDto;
import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.dto.PlayerComparisonDto;
import com.crickethub.dto.PlayerMatchHistoryDto;
import com.crickethub.dto.PlayerSummaryDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class PlayerComparisonService {

    private final PlayerService playerService;
    private final BattingStatisticsService battingStatisticsService;
    private final BowlingStatisticsService bowlingStatisticsService;
    private final PlayerCareerService playerCareerService;

    public PlayerComparisonService(
        PlayerService playerService,
        BattingStatisticsService battingStatisticsService,
        BowlingStatisticsService bowlingStatisticsService,
        PlayerCareerService playerCareerService
    ) {
        this.playerService = playerService;
        this.battingStatisticsService = battingStatisticsService;
        this.bowlingStatisticsService = bowlingStatisticsService;
        this.playerCareerService = playerCareerService;
    }

    public PlayerComparisonDto comparePlayers(
        List<Long> playerIds,
        String format,
        Long tournamentId,
        String season
    ) {
        if (playerIds == null || playerIds.size() < 2) {
            throw new IllegalArgumentException("Please select at least 2 players to compare");
        }

        List<Long> distinctIds = playerIds.stream().distinct().limit(4).toList();
        if (distinctIds.size() < 2) {
            throw new IllegalArgumentException("Please select at least 2 different players");
        }

        List<PlayerComparisonDto.ComparedPlayerDto> compared = new ArrayList<>();
        for (Long id : distinctIds) {
            PlayerSummaryDto player = playerService.getPlayerById(id);
            BattingStatsDto batting = battingStatisticsService.computeBattingStats(id, format, season, tournamentId);
            BowlingStatsDto bowling = bowlingStatisticsService.computeBowlingStats(id, format, season, tournamentId);

            Map<String, BattingStatsDto> formatBreakdown = new LinkedHashMap<>();
            for (String fmt : List.of("T20", "ODI", "Test")) {
                formatBreakdown.put(fmt, battingStatisticsService.computeBattingStats(id, fmt, season, tournamentId));
            }

            List<PlayerMatchHistoryDto> recent = playerCareerService
                .getMatchHistory(id, format, season, tournamentId)
                .stream()
                .limit(5)
                .toList();

            compared.add(new PlayerComparisonDto.ComparedPlayerDto(
                player, batting, bowling, formatBreakdown, recent
            ));
        }

        String scope = (format != null && !format.isBlank()) ? format.toUpperCase() : "OVERALL";
        return new PlayerComparisonDto(scope, compared);
    }
}

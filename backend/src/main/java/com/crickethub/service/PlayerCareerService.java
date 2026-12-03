package com.crickethub.service;

import com.crickethub.dto.BattingStatsDto;
import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.dto.PlayerCareerStatsDto;
import com.crickethub.dto.PlayerMatchHistoryDto;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PlayerCareerService {

    private final PlayerService playerService;
    private final BattingStatisticsService battingStatisticsService;
    private final BowlingStatisticsService bowlingStatisticsService;
    private final PlayerInningsStatsRepository statsRepository;

    public PlayerCareerService(
        PlayerService playerService,
        BattingStatisticsService battingStatisticsService,
        BowlingStatisticsService bowlingStatisticsService,
        PlayerInningsStatsRepository statsRepository
    ) {
        this.playerService = playerService;
        this.battingStatisticsService = battingStatisticsService;
        this.bowlingStatisticsService = bowlingStatisticsService;
        this.statsRepository = statsRepository;
    }

    public PlayerCareerStatsDto getCareerStatistics(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        PlayerSummaryDto player = playerService.getPlayerById(playerId);
        BattingStatsDto batting = battingStatisticsService.computeBattingStats(
            playerId, format, season, tournamentId
        );
        BowlingStatsDto bowling = bowlingStatisticsService.computeBowlingStats(
            playerId, format, season, tournamentId
        );
        return new PlayerCareerStatsDto(player, batting, bowling);
    }

    public List<PlayerMatchHistoryDto> getMatchHistory(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        playerService.getPlayerById(playerId);
        List<PlayerInningsStats> rows = statsRepository.findFilteredByPlayer(
            playerId,
            (format == null || format.isBlank()) ? null : format.trim(),
            (season == null || season.isBlank()) ? null : season.trim(),
            tournamentId
        );

        return rows.stream().map(s -> {
            Match m = s.getInnings().getMatch();
            return new PlayerMatchHistoryDto(
                m.getId(),
                m.getMatchTitle() != null ? m.getMatchTitle() : m.getTeam1().getName() + " vs " + m.getTeam2().getName(),
                m.getFormat(),
                m.getMatchDate(),
                m.getVenue(),
                m.getTournament() != null ? m.getTournament().getName() : null,
                s.getRuns(),
                s.getBallsFaced(),
                s.isOut(),
                s.getOversBowledFormatted(),
                s.getWicketsTaken(),
                s.getRunsConceded(),
                m.getStatus(),
                m.getResultSummary()
            );
        }).toList();
    }
}

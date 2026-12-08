package com.crickethub.service;

import com.crickethub.dto.BattingStatsDto;
import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.dto.FieldingStatsDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerCareerStatsDto;
import com.crickethub.dto.PlayerCareerStatsDto.FormatStatsBreakdownDto;
import com.crickethub.dto.PlayerCareerStatsDto.TournamentStatsBreakdownDto;
import com.crickethub.dto.PlayerMatchHistoryDto;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.entity.Tournament;
import com.crickethub.repository.BallDeliveryRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PlayerCareerService {

    private final PlayerService playerService;
    private final BattingStatisticsService battingStatisticsService;
    private final BowlingStatisticsService bowlingStatisticsService;
    private final PlayerInningsStatsRepository statsRepository;
    private final BallDeliveryRepository deliveryRepository;

    public PlayerCareerService(
        PlayerService playerService,
        BattingStatisticsService battingStatisticsService,
        BowlingStatisticsService bowlingStatisticsService,
        PlayerInningsStatsRepository statsRepository,
        BallDeliveryRepository deliveryRepository
    ) {
        this.playerService = playerService;
        this.battingStatisticsService = battingStatisticsService;
        this.bowlingStatisticsService = bowlingStatisticsService;
        this.statsRepository = statsRepository;
        this.deliveryRepository = deliveryRepository;
    }

    public PlayerCareerStatsDto getCareerStatistics(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        return getCareerStatistics(playerId, format, season, tournamentId, null, null);
    }

    public PlayerCareerStatsDto getCareerStatistics(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        return getCareerStatistics(playerId, format, season, tournamentId, startDate, endDate, false);
    }

    public PlayerCareerStatsDto getCareerStatistics(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate,
        boolean completedOnly
    ) {
        PlayerSummaryDto player = playerService.getPlayerById(playerId);
        String normFormat = normalize(format);
        String normSeason = normalize(season);

        List<PlayerInningsStats> rows = completedOnly
            ? statsRepository.findCompletedByPlayer(
                playerId, normFormat, normSeason, tournamentId, startDate, endDate)
            : statsRepository.findActiveOrCompletedByPlayer(
                playerId, normFormat, normSeason, tournamentId, startDate, endDate);

        BattingStatsDto batting = battingStatisticsService.computeFromRows(rows);
        long[] extras = bowlingStatisticsService.fetchBowlerExtras(
            playerId, normFormat, normSeason, tournamentId, startDate, endDate
        );
        BowlingStatsDto bowling = bowlingStatisticsService.computeFromRows(rows, extras[0], extras[1]);

        List<FormatStatsBreakdownDto> formatBreakdown = buildFormatBreakdown(rows);
        List<TournamentStatsBreakdownDto> tournamentBreakdown = buildTournamentBreakdown(rows);
        FieldingStatsDto fielding = computeFieldingStats(
            playerId, normFormat, normSeason, tournamentId, startDate, endDate
        );

        return new PlayerCareerStatsDto(
            player,
            batting,
            bowling,
            fielding,
            formatBreakdown,
            tournamentBreakdown
        );
    }

    private FieldingStatsDto computeFieldingStats(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        Object[] result = deliveryRepository.sumFieldingStats(
            playerId, format, season, tournamentId, startDate, endDate
        );
        if (result == null || result.length == 0) {
            return FieldingStatsDto.unavailable();
        }
        Object[] row = (result[0] instanceof Object[] nested) ? nested : result;
        if (row.length < 5) {
            return FieldingStatsDto.unavailable();
        }
        int catches = row[0] instanceof Number n ? n.intValue() : 0;
        int runOuts = row[1] instanceof Number n ? n.intValue() : 0;
        int stumpings = row[2] instanceof Number n ? n.intValue() : 0;
        long attributed = row[3] instanceof Number n ? n.longValue() : 0L;
        long unattributed = row[4] instanceof Number n ? n.longValue() : 0L;

        if (attributed == 0 && catches == 0 && runOuts == 0 && stumpings == 0) {
            return FieldingStatsDto.unavailable();
        }
        return FieldingStatsDto.available(catches, runOuts, stumpings, unattributed > 0);
    }

    public List<PlayerMatchHistoryDto> getMatchHistory(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        return getMatchHistory(playerId, format, season, tournamentId, null, null);
    }

    public List<PlayerMatchHistoryDto> getMatchHistory(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate
    ) {
        playerService.getPlayerById(playerId);
        List<PlayerInningsStats> rows = statsRepository.findCompletedByPlayer(
            playerId,
            normalize(format),
            normalize(season),
            tournamentId,
            startDate,
            endDate
        );
        return rows.stream().map(this::toHistoryDto).toList();
    }

    public PagedResponse<PlayerMatchHistoryDto> getMatchHistoryPaged(
        Long playerId,
        String format,
        String season,
        Long tournamentId,
        LocalDate startDate,
        LocalDate endDate,
        int page,
        int size
    ) {
        playerService.getPlayerById(playerId);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Page<PlayerInningsStats> result = statsRepository.findCompletedByPlayerPaged(
            playerId,
            normalize(format),
            normalize(season),
            tournamentId,
            startDate,
            endDate,
            PageRequest.of(safePage, safeSize)
        );
        return PagedResponse.from(result.map(this::toHistoryDto));
    }

    private PlayerMatchHistoryDto toHistoryDto(PlayerInningsStats s) {
        Innings innings = s.getInnings();
        Match m = innings.getMatch();
        boolean batted = s.getBattingOrder() != null || s.getBallsFaced() > 0 || s.isOut();
        String dismissal = s.isOut()
            ? (s.getDismissalText() != null && !s.getDismissalText().isBlank() ? s.getDismissalText() : "Out")
            : (batted ? "Not out" : "DNB");

        String opponentName = null;
        if (batted && innings.getBowlingTeam() != null) {
            opponentName = innings.getBowlingTeam().getName();
        } else if (s.getBallsBowled() > 0 && innings.getBattingTeam() != null) {
            opponentName = innings.getBattingTeam().getName();
        } else if (innings.getBowlingTeam() != null) {
            opponentName = innings.getBowlingTeam().getName();
        }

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
            dismissal,
            opponentName,
            s.getOversBowledFormatted(),
            s.getWicketsTaken(),
            s.getRunsConceded(),
            false,
            m.getStatus(),
            m.getResultSummary()
        );
    }

    private List<FormatStatsBreakdownDto> buildFormatBreakdown(List<PlayerInningsStats> rows) {
        Map<String, List<PlayerInningsStats>> byFormat = rows.stream()
            .filter(s -> s.getInnings().getMatch().getFormat() != null)
            .collect(Collectors.groupingBy(
                s -> s.getInnings().getMatch().getFormat().trim().toUpperCase(),
                LinkedHashMap::new,
                Collectors.toList()
            ));

        return byFormat.entrySet().stream()
            .map(entry -> {
                BattingStatsDto bat = battingStatisticsService.computeFromRows(entry.getValue());
                BowlingStatsDto bowl = bowlingStatisticsService.computeFromRows(entry.getValue(), 0L, 0L);
                long matches = entry.getValue().stream()
                    .map(s -> s.getInnings().getMatch().getId())
                    .distinct()
                    .count();
                return new FormatStatsBreakdownDto(
                    entry.getKey(),
                    matches,
                    bat.inningsPlayed(),
                    bat.totalRuns(),
                    bat.battingAverage(),
                    bat.strikeRate(),
                    bat.highestScore(),
                    bowl.wickets(),
                    bowl.economyRate(),
                    bowl.bestBowlingFigures()
                );
            })
            .sorted(Comparator.comparing(FormatStatsBreakdownDto::format))
            .toList();
    }

    private List<TournamentStatsBreakdownDto> buildTournamentBreakdown(List<PlayerInningsStats> rows) {
        Map<Long, List<PlayerInningsStats>> byTournament = rows.stream()
            .filter(s -> s.getInnings().getMatch().getTournament() != null)
            .collect(Collectors.groupingBy(
                s -> s.getInnings().getMatch().getTournament().getId(),
                LinkedHashMap::new,
                Collectors.toList()
            ));

        return byTournament.entrySet().stream()
            .map(entry -> {
                Tournament t = entry.getValue().get(0).getInnings().getMatch().getTournament();
                BattingStatsDto bat = battingStatisticsService.computeFromRows(entry.getValue());
                BowlingStatsDto bowl = bowlingStatisticsService.computeFromRows(entry.getValue(), 0L, 0L);
                long matches = entry.getValue().stream()
                    .map(s -> s.getInnings().getMatch().getId())
                    .distinct()
                    .count();
                return new TournamentStatsBreakdownDto(
                    t.getId(),
                    t.getName(),
                    t.getSeason(),
                    matches,
                    bat.totalRuns(),
                    bat.battingAverage(),
                    bowl.wickets(),
                    bowl.economyRate()
                );
            })
            .toList();
    }

    private String normalize(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}

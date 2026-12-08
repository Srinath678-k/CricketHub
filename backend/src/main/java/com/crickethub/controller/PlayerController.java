package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.BattingStatsDto;
import com.crickethub.dto.BowlingStatsDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerCareerStatsDto;
import com.crickethub.dto.PlayerComparisonDto;
import com.crickethub.dto.PlayerMatchHistoryDto;
import com.crickethub.dto.PlayerRequest;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.service.BattingStatisticsService;
import com.crickethub.service.BowlingStatisticsService;
import com.crickethub.service.PlayerCareerService;
import com.crickethub.service.PlayerComparisonService;
import com.crickethub.service.PlayerService;
import com.crickethub.service.RankingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

        private final PlayerService playerService;
        private final PlayerCareerService playerCareerService;
        private final BattingStatisticsService battingStatisticsService;
        private final BowlingStatisticsService bowlingStatisticsService;
        private final PlayerComparisonService playerComparisonService;
        private final RankingService rankingService;

        public PlayerController(
                        PlayerService playerService,
                        PlayerCareerService playerCareerService,
                        BattingStatisticsService battingStatisticsService,
                        BowlingStatisticsService bowlingStatisticsService,
                        PlayerComparisonService playerComparisonService,
                        RankingService rankingService) {
                this.playerService = playerService;
                this.playerCareerService = playerCareerService;
                this.battingStatisticsService = battingStatisticsService;
                this.bowlingStatisticsService = bowlingStatisticsService;
                this.playerComparisonService = playerComparisonService;
                this.rankingService = rankingService;
        }

        @GetMapping
        public ResponseEntity<ApiResponse<PagedResponse<PlayerSummaryDto>>> getPlayers(
                        @RequestParam(required = false) String search,
                        @RequestParam(required = false) String nationality,
                        @RequestParam(required = false) String role,
                        @RequestParam(required = false) Long teamId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        @RequestParam(defaultValue = "fullName") String sortBy,
                        @RequestParam(defaultValue = "asc") String sortDir) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Players retrieved successfully",
                                                playerService.getPlayers(search, nationality, role, teamId, page, size,
                                                                sortBy, sortDir)));
        }

        @GetMapping("/{id}")
        public ResponseEntity<ApiResponse<PlayerSummaryDto>> getPlayerById(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Player retrieved successfully", playerService.getPlayerById(id)));
        }

        @GetMapping("/me")
        public ResponseEntity<ApiResponse<PlayerSummaryDto>> getMyPlayerProfile(Authentication authentication) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Player profile retrieved",
                                                playerService.getMyPlayerProfile(authentication)));
        }

        @PutMapping("/me")
        public ResponseEntity<ApiResponse<PlayerSummaryDto>> upsertMyPlayerProfile(
                        Authentication authentication,
                        @Valid @RequestBody PlayerRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Player profile saved",
                                                playerService.upsertMyPlayerProfile(request, authentication)));
        }

        @PostMapping
        @PreAuthorize("hasRole('ADMIN')")
        public ResponseEntity<ApiResponse<PlayerSummaryDto>> createPlayer(
                        @Valid @RequestBody PlayerRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Player created successfully",
                                                playerService.createPlayer(request)));
        }

        @PutMapping("/{id}")
        public ResponseEntity<ApiResponse<PlayerSummaryDto>> updatePlayer(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody PlayerRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Player updated successfully",
                                                playerService.updatePlayer(id, request, authentication)));
        }

        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN')")
        public ResponseEntity<ApiResponse<Void>> deletePlayer(@PathVariable Long id) {
                playerService.deletePlayer(id);
                return ResponseEntity.ok(ApiResponse.ok("Player deleted successfully", null));
        }

        @GetMapping("/{id}/statistics")
        public ResponseEntity<ApiResponse<PlayerCareerStatsDto>> getPlayerStatistics(
                        @PathVariable Long id,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String season,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(defaultValue = "false") boolean completedOnly) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Player career statistics retrieved",
                                                playerCareerService.getCareerStatistics(id, format, season,
                                                                tournamentId, startDate, endDate, completedOnly)));
        }

        @GetMapping("/{id}/batting-statistics")
        public ResponseEntity<ApiResponse<BattingStatsDto>> getBattingStatistics(
                        @PathVariable Long id,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String season,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(defaultValue = "false") boolean completedOnly) {
                playerService.getPlayerById(id);
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Batting statistics retrieved",
                                                battingStatisticsService.computeBattingStats(id, format, season,
                                                                tournamentId, startDate, endDate, completedOnly)));
        }

        @GetMapping("/{id}/bowling-statistics")
        public ResponseEntity<ApiResponse<BowlingStatsDto>> getBowlingStatistics(
                        @PathVariable Long id,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String season,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(defaultValue = "false") boolean completedOnly) {
                playerService.getPlayerById(id);
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Bowling statistics retrieved",
                                                bowlingStatisticsService.computeBowlingStats(id, format, season,
                                                                tournamentId, startDate, endDate, completedOnly)));
        }

        @GetMapping("/{id}/match-history")
        public ResponseEntity<ApiResponse<List<PlayerMatchHistoryDto>>> getMatchHistory(
                        @PathVariable Long id,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String season,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Player match history retrieved",
                                                playerCareerService.getMatchHistory(id, format, season, tournamentId,
                                                                startDate, endDate)));
        }

        @GetMapping("/{id}/match-history/paged")
        public ResponseEntity<ApiResponse<PagedResponse<PlayerMatchHistoryDto>>> getMatchHistoryPaged(
                        @PathVariable Long id,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String season,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Player match history retrieved",
                                                playerCareerService.getMatchHistoryPaged(id, format, season,
                                                                tournamentId, startDate, endDate, page, size)));
        }

        @GetMapping("/compare")
        public ResponseEntity<ApiResponse<PlayerComparisonDto>> comparePlayers(
                        @RequestParam List<Long> playerIds,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) Long tournamentId,
                        @RequestParam(required = false) String season) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Player comparison retrieved",
                                                playerComparisonService.comparePlayers(playerIds, format, tournamentId,
                                                                season)));
        }

        @GetMapping("/{id}/ranking-history")
        public ResponseEntity<ApiResponse<PlayerComparisonDto.RankingHistoryDto>> getRankingHistory(
                        @PathVariable Long id,
                        @RequestParam(defaultValue = "BATTING") String category,
                        @RequestParam(defaultValue = "OVERALL") String format) {
                playerService.getPlayerById(id);
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Player ranking history retrieved",
                                                rankingService.getPlayerRankingHistory(id, category, format)));
        }
}

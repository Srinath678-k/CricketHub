package com.crickethub.controller;

import com.crickethub.dto.AllRounderRankingRowDto;
import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.BattingRankingRowDto;
import com.crickethub.dto.BowlingRankingRowDto;
import com.crickethub.dto.RankingLeaderboardDto;
import com.crickethub.dto.TopPerformersDto;
import com.crickethub.service.RankingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    @GetMapping("/batting")
    public ResponseEntity<ApiResponse<RankingLeaderboardDto<BattingRankingRowDto>>> getBattingRankings(
        @RequestParam(required = false) String format,
        @RequestParam(required = false) Long tournamentId,
        @RequestParam(required = false) String season,
        @RequestParam(required = false) String country,
        @RequestParam(required = false) Long teamId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "runs") String sortBy,
        @RequestParam(defaultValue = "true") boolean qualifiedOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Batting rankings retrieved",
                rankingService.getBattingRankings(format, tournamentId, season, country, teamId, startDate, endDate, sortBy, qualifiedOnly, page, size)
            )
        );
    }

    @GetMapping("/bowling")
    public ResponseEntity<ApiResponse<RankingLeaderboardDto<BowlingRankingRowDto>>> getBowlingRankings(
        @RequestParam(required = false) String format,
        @RequestParam(required = false) Long tournamentId,
        @RequestParam(required = false) String season,
        @RequestParam(required = false) String country,
        @RequestParam(required = false) Long teamId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "wickets") String sortBy,
        @RequestParam(defaultValue = "true") boolean qualifiedOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Bowling rankings retrieved",
                rankingService.getBowlingRankings(format, tournamentId, season, country, teamId, startDate, endDate, sortBy, qualifiedOnly, page, size)
            )
        );
    }

    @GetMapping("/all-rounders")
    public ResponseEntity<ApiResponse<RankingLeaderboardDto<AllRounderRankingRowDto>>> getAllRounderRankings(
        @RequestParam(required = false) String format,
        @RequestParam(required = false) Long tournamentId,
        @RequestParam(required = false) String season,
        @RequestParam(required = false) String country,
        @RequestParam(required = false) Long teamId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                "All-rounder rankings retrieved",
                rankingService.getAllRounderRankings(format, tournamentId, season, country, teamId, startDate, endDate, page, size)
            )
        );
    }

    @GetMapping("/top-performers")
    public ResponseEntity<ApiResponse<TopPerformersDto>> getTopPerformers(
        @RequestParam(required = false) String format,
        @RequestParam(required = false) Long tournamentId,
        @RequestParam(required = false) String season
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Top performers retrieved",
                rankingService.getTopPerformers(format, tournamentId, season)
            )
        );
    }
}

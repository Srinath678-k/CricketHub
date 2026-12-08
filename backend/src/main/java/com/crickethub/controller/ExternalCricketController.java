package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.ExternalCricketDto.ExternalFeedResponse;
import com.crickethub.dto.ExternalCricketDto.ExternalMatchDto;
import com.crickethub.dto.ExternalCricketDto.ExternalPlayerDto;
import com.crickethub.dto.ExternalCricketDto.ExternalScorecardDto;
import com.crickethub.dto.ExternalCricketDto.ExternalSeriesDto;
import com.crickethub.dto.ExternalCricketDto.ExternalStatusDto;
import com.crickethub.service.CricketDataProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/external", "/api/external-cricket"})
public class ExternalCricketController {

    private final CricketDataProvider externalService;

    public ExternalCricketController(CricketDataProvider externalService) {
        this.externalService = externalService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<ExternalStatusDto>> getStatus() {
        return ResponseEntity.ok(ApiResponse.ok("External cricket API status", externalService.getStatus()));
    }

    @GetMapping("/matches/live")
    public ResponseEntity<ApiResponse<ExternalFeedResponse<ExternalMatchDto>>> getLiveMatches() {
        return ResponseEntity.ok(ApiResponse.ok("External live matches", externalService.getLiveMatches()));
    }

    @GetMapping("/matches/upcoming")
    public ResponseEntity<ApiResponse<ExternalFeedResponse<ExternalMatchDto>>> getUpcomingMatches() {
        return ResponseEntity.ok(ApiResponse.ok("External upcoming matches", externalService.getUpcomingMatches()));
    }

    @GetMapping("/matches")
    public ResponseEntity<ApiResponse<ExternalFeedResponse<ExternalMatchDto>>> getMatches() {
        return ResponseEntity.ok(ApiResponse.ok("External matches", externalService.getMatches()));
    }

    @GetMapping("/matches/{externalId}")
    public ResponseEntity<ApiResponse<ExternalScorecardDto>> getMatchDetails(@PathVariable String externalId) {
        return ResponseEntity.ok(ApiResponse.ok("External match details", externalService.getMatchScorecard(externalId)));
    }

    @GetMapping("/matches/{externalId}/scorecard")
    public ResponseEntity<ApiResponse<ExternalScorecardDto>> getMatchScorecard(@PathVariable String externalId) {
        return ResponseEntity.ok(ApiResponse.ok("External match scorecard", externalService.getMatchScorecard(externalId)));
    }

    @GetMapping("/series")
    public ResponseEntity<ApiResponse<ExternalFeedResponse<ExternalSeriesDto>>> getSeries() {
        return ResponseEntity.ok(ApiResponse.ok("External cricket series", externalService.getSeries()));
    }

    @GetMapping("/players")
    public ResponseEntity<ApiResponse<ExternalFeedResponse<ExternalPlayerDto>>> searchPlayers(
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.ok("External players", externalService.searchPlayers(search)));
    }
}

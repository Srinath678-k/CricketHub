package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.MatchAnalysisDto;
import com.crickethub.dto.MatchRequest;
import com.crickethub.dto.MatchScorecardDto;
import com.crickethub.dto.MatchStatusRequest;
import com.crickethub.dto.MatchSummaryDto;
import com.crickethub.dto.MyLiveMatchDto;
import com.crickethub.dto.OverSummaryDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PartnershipDto;
import com.crickethub.service.MatchAnalysisService;
import com.crickethub.service.MatchService;
import com.crickethub.service.ScorecardService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final ScorecardService scorecardService;
    private final MatchAnalysisService matchAnalysisService;

    public MatchController(
        MatchService matchService,
        ScorecardService scorecardService,
        MatchAnalysisService matchAnalysisService
    ) {
        this.matchService = matchService;
        this.scorecardService = scorecardService;
        this.matchAnalysisService = matchAnalysisService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<MatchSummaryDto>>> getMatches(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String format,
        @RequestParam(required = false) Long tournamentId,
        @RequestParam(required = false) Long teamId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate matchDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size,
        @RequestParam(defaultValue = "matchDate") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Matches retrieved successfully",
                matchService.getMatches(search, status, format, tournamentId, teamId, matchDate, page, size, sortBy, sortDir)
            )
        );
    }

    @GetMapping("/my-live")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<MyLiveMatchDto>>> getMyLiveMatches(Authentication authentication) {
        return ResponseEntity.ok(
            ApiResponse.ok("Scorable live matches retrieved", matchService.getMyLiveMatches(authentication))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MatchSummaryDto>> getMatchById(@PathVariable Long id) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match retrieved successfully", matchService.getMatchById(id))
        );
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MatchSummaryDto>> createMatch(
        Authentication authentication,
        @Valid @RequestBody MatchRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Match created successfully", matchService.createMatch(request, authentication)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MatchSummaryDto>> updateMatch(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody MatchRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match updated successfully", matchService.updateMatch(id, request, authentication))
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MatchSummaryDto>> updateMatchStatus(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody MatchStatusRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match status updated successfully", matchService.updateMatchStatus(id, request, authentication))
        );
    }

    @PatchMapping("/{id}/player-of-the-match")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MatchSummaryDto>> setPlayerOfTheMatch(
        Authentication authentication,
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        String potm = body != null ? body.get("playerOfTheMatch") : null;
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Player of the Match updated",
                matchService.setPlayerOfTheMatch(id, potm, authentication)
            )
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> deleteMatch(
        Authentication authentication,
        @PathVariable Long id
    ) {
        matchService.deleteMatch(id, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Match deleted successfully", null));
    }

    @GetMapping("/{id}/scorecard")
    public ResponseEntity<ApiResponse<MatchScorecardDto>> getMatchScorecard(@PathVariable Long id) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match scorecard retrieved", scorecardService.getMatchScorecard(id))
        );
    }

    @GetMapping("/{id}/partnerships")
    public ResponseEntity<ApiResponse<Map<Integer, List<PartnershipDto>>>> getMatchPartnerships(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match partnerships retrieved", scorecardService.getMatchPartnerships(id))
        );
    }

    @GetMapping("/{id}/over-summary")
    public ResponseEntity<ApiResponse<Map<Integer, List<OverSummaryDto>>>> getMatchOverSummary(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match over summary retrieved", scorecardService.getMatchOverSummaries(id))
        );
    }

    @GetMapping("/{id}/analysis")
    public ResponseEntity<ApiResponse<MatchAnalysisDto>> getMatchAnalysis(@PathVariable Long id) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match analysis retrieved", matchAnalysisService.getMatchAnalysis(id))
        );
    }
}

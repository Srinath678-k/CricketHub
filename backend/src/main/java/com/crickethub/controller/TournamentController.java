package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.CreateFixtureRequest;
import com.crickethub.dto.KnockoutBracketDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PointsTableDto;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.TournamentOverviewDto;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.dto.TournamentSummaryDto;
import com.crickethub.service.TournamentFixtureService;
import com.crickethub.service.TournamentService;
import com.crickethub.service.TournamentStandingsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController {

        private final TournamentService tournamentService;
        private final TournamentFixtureService fixtureService;
        private final TournamentStandingsService standingsService;

        public TournamentController(
                        TournamentService tournamentService,
                        TournamentFixtureService fixtureService,
                        TournamentStandingsService standingsService) {
                this.tournamentService = tournamentService;
                this.fixtureService = fixtureService;
                this.standingsService = standingsService;
        }

        @GetMapping
        public ResponseEntity<ApiResponse<PagedResponse<TournamentSummaryDto>>> getTournaments(
                        @RequestParam(required = false) String search,
                        @RequestParam(required = false) String format,
                        @RequestParam(required = false) String status,
                        @RequestParam(required = false) String season,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        @RequestParam(defaultValue = "startDate") String sortBy,
                        @RequestParam(defaultValue = "asc") String sortDir) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Tournaments retrieved successfully",
                                                tournamentService.getTournaments(search, format, status, season, page,
                                                                size, sortBy, sortDir)));
        }

        @GetMapping("/{id}")
        public ResponseEntity<ApiResponse<TournamentSummaryDto>> getTournamentById(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament retrieved successfully",
                                                tournamentService.getTournamentById(id)));
        }

    @PostMapping
    public ResponseEntity<ApiResponse<TournamentSummaryDto>> createTournament(
            Authentication authentication,
            @Valid @RequestBody TournamentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Tournament created successfully", tournamentService.createTournament(request, authentication)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TournamentSummaryDto>> updateTournament(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody TournamentRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok("Tournament updated successfully", tournamentService.updateTournament(id, request, authentication)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTournament(
            Authentication authentication,
            @PathVariable Long id) {
        tournamentService.deleteTournament(id, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Tournament deleted successfully", null));
    }

        @GetMapping("/{id}/fixtures")
        public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> getFixtures(
                        @PathVariable Long id,
                        @RequestParam(required = false) String status,
                        @RequestParam(required = false) Long teamId,
                        @RequestParam(required = false) String stage) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament fixtures retrieved",
                                                fixtureService.getTournamentFixtures(id, status, teamId, stage)));
        }

    @PostMapping("/{id}/fixtures")
    public ResponseEntity<ApiResponse<TournamentFixtureDto>> createFixture(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody CreateFixtureRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Fixture created successfully", fixtureService.createFixture(id, request, authentication)));
    }

        @GetMapping("/{id}/points-table")
        public ResponseEntity<ApiResponse<PointsTableDto>> getPointsTable(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Points table retrieved", standingsService.getPointsTable(id)));
        }

        @GetMapping("/{id}/standings")
        public ResponseEntity<ApiResponse<PointsTableDto>> getStandings(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament standings retrieved", standingsService.getPointsTable(id)));
        }

        @GetMapping("/{id}/overview")
        public ResponseEntity<ApiResponse<TournamentOverviewDto>> getOverview(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament overview retrieved", standingsService.getOverview(id)));
        }

        @GetMapping("/{id}/bracket")
        public ResponseEntity<ApiResponse<KnockoutBracketDto>> getBracket(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Knockout bracket retrieved", standingsService.getBracket(id)));
        }
}

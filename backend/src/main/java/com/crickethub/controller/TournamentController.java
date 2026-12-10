package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.CreateFixtureRequest;
import com.crickethub.dto.KnockoutBracketDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PointsTableDto;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.TournamentManagementDtos.AdvanceKnockoutRequest;
import com.crickethub.dto.TournamentManagementDtos.FixturePreviewDto;
import com.crickethub.dto.TournamentManagementDtos.GenerateFixturesRequest;
import com.crickethub.dto.TournamentManagementDtos.RegistrationStatusRequest;
import com.crickethub.dto.TournamentManagementDtos.TeamRegistrationDto;
import com.crickethub.dto.TournamentManagementDtos.TeamRegistrationRequest;
import com.crickethub.dto.TournamentManagementDtos.TournamentStatusRequest;
import com.crickethub.dto.TournamentOverviewDto;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.dto.TournamentSummaryDto;
import com.crickethub.service.TournamentFixtureService;
import com.crickethub.service.TournamentService;
import com.crickethub.service.TournamentStandingsService;
import jakarta.validation.Valid;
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
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TournamentSummaryDto>> createTournament(
                        Authentication authentication,
                        @Valid @RequestBody TournamentRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Tournament created successfully",
                                                tournamentService.createTournament(request, authentication)));
        }

        @PutMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TournamentSummaryDto>> updateTournament(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody TournamentRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament updated successfully",
                                                tournamentService.updateTournament(id, request, authentication)));
        }

        @PatchMapping("/{id}/status")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TournamentSummaryDto>> setTournamentStatus(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody TournamentStatusRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament status updated",
                                                tournamentService.setTournamentStatus(id, request.status(), authentication)));
        }

        @DeleteMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<Void>> deleteTournament(
                        Authentication authentication,
                        @PathVariable Long id) {
                tournamentService.deleteTournament(id, authentication);
                return ResponseEntity.ok(ApiResponse.ok("Tournament deleted successfully", null));
        }

        @GetMapping("/{id}/teams")
        public ResponseEntity<ApiResponse<List<TeamRegistrationDto>>> getTeamRegistrations(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament team registrations retrieved",
                                                tournamentService.getTeamRegistrations(id)));
        }

        @PostMapping("/{id}/teams/register")
        public ResponseEntity<ApiResponse<TeamRegistrationDto>> registerTeam(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody TeamRegistrationRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Team registered for tournament",
                                                tournamentService.registerTeam(id, request.teamId(), authentication)));
        }

        @PatchMapping("/{id}/teams/{teamId}/status")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TeamRegistrationDto>> reviewTeamRegistration(
                        Authentication authentication,
                        @PathVariable Long id,
                        @PathVariable Long teamId,
                        @Valid @RequestBody RegistrationStatusRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team registration updated", tournamentService.reviewTeamRegistration(id,
                                                teamId, request.status(), authentication)));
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
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TournamentFixtureDto>> createFixture(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody CreateFixtureRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Fixture created successfully",
                                                fixtureService.createFixture(id, request, authentication)));
        }

        @PostMapping("/{id}/fixtures/preview")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<FixturePreviewDto>> previewFixtures(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody GenerateFixturesRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Fixture draft generated",
                                                fixtureService.previewGeneratedFixtures(id, request, authentication)));
        }

        @PostMapping("/{id}/fixtures/generate")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> generateAndPublishFixtures(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody GenerateFixturesRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Fixtures generated and published", fixtureService
                                                .generateAndPublishFixtures(id, request, authentication)));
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

        @PostMapping("/{id}/standings/recalculate")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<PointsTableDto>> recalculateStandings(
                        Authentication authentication,
                        @PathVariable Long id) {
                standingsService.recordStandingsSnapshotAndBroadcast(id, authentication);
                return ResponseEntity.ok(
                                ApiResponse.ok("Tournament standings recalculated",
                                                standingsService.getPointsTable(id)));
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

    @PostMapping("/{id}/knockout/advance")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> advanceKnockout(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody(required = false) AdvanceKnockoutRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Next knockout round generated", standingsService.advanceKnockoutRound(id, request, authentication)));
    }
}

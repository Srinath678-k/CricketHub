package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.UpdateFixtureRequest;
import com.crickethub.service.TournamentFixtureService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/fixtures")
public class FixtureController {

    private final TournamentFixtureService fixtureService;

    public FixtureController(TournamentFixtureService fixtureService) {
        this.fixtureService = fixtureService;
    }

    @GetMapping("/upcoming")
    public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> getUpcomingFixtures() {
        return ResponseEntity.ok(
            ApiResponse.ok("Upcoming fixtures retrieved", fixtureService.getGlobalFixturesByStatus("UPCOMING"))
        );
    }

    @GetMapping("/live")
    public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> getLiveFixtures() {
        return ResponseEntity.ok(
            ApiResponse.ok("Live fixtures retrieved", fixtureService.getGlobalFixturesByStatus("LIVE"))
        );
    }

    @GetMapping("/completed")
    public ResponseEntity<ApiResponse<List<TournamentFixtureDto>>> getCompletedFixtures() {
        return ResponseEntity.ok(
            ApiResponse.ok("Completed fixtures retrieved", fixtureService.getGlobalFixturesByStatus("COMPLETED"))
        );
    }

    @PutMapping("/{fixtureId}")
    public ResponseEntity<ApiResponse<TournamentFixtureDto>> updateFixture(
        Authentication authentication,
        @PathVariable Long fixtureId,
        @Valid @RequestBody UpdateFixtureRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Fixture updated successfully", fixtureService.updateFixture(fixtureId, request, authentication))
        );
    }

    @DeleteMapping("/{fixtureId}")
    public ResponseEntity<ApiResponse<Void>> deleteFixture(
        Authentication authentication,
        @PathVariable Long fixtureId
    ) {
        fixtureService.deleteFixture(fixtureId, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Fixture deleted successfully", null));
    }
}

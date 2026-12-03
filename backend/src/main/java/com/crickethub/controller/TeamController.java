package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.service.TeamService;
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

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<TeamSummaryDto>>> getTeams(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String format,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Teams retrieved successfully",
                        teamService.getTeams(search, country, format, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamSummaryDto>> getTeamById(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.ok("Team retrieved successfully", teamService.getTeamById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TeamSummaryDto>> createTeam(
        Authentication authentication,
            @Valid @RequestBody TeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Team created successfully", teamService.createTeam(request, authentication)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamSummaryDto>> updateTeam(
        Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody TeamRequest request) {
        return ResponseEntity.ok(
            ApiResponse.ok("Team updated successfully", teamService.updateTeam(id, request, authentication))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTeam(
        Authentication authentication,
        @PathVariable Long id
    ) {
        teamService.deleteTeam(id, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Team deleted successfully", null));
    }
}

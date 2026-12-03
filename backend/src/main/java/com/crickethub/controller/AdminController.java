package com.crickethub.controller;

import com.crickethub.dto.AdminOverviewDto;
import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.service.AdminService;
import com.crickethub.service.MatchService;
import com.crickethub.service.TeamService;
import com.crickethub.service.TournamentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final TeamService teamService;
    private final MatchService matchService;
    private final TournamentService tournamentService;

    public AdminController(
        AdminService adminService,
        TeamService teamService,
        MatchService matchService,
        TournamentService tournamentService
    ) {
        this.adminService = adminService;
        this.teamService = teamService;
        this.matchService = matchService;
        this.tournamentService = tournamentService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AdminOverviewDto>> getOverview() {
        return ResponseEntity.ok(ApiResponse.ok("Admin overview retrieved", adminService.getOverview()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserSummaryDto>>> getUsers(
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", adminService.getUsers(search)));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserSummaryDto>> updateUserStatus(
        @PathVariable Long id,
        @RequestBody Map<String, Boolean> body
    ) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(ApiResponse.ok("User status updated", adminService.updateUserStatus(id, active)));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse<UserSummaryDto>> updateUserRole(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        String role = body.getOrDefault("role", "PLAYER");
        return ResponseEntity.ok(ApiResponse.ok("User role updated", adminService.updateUserRole(id, role)));
    }

    @DeleteMapping("/teams/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTeam(@PathVariable Long id) {
        teamService.deleteTeam(id);
        return ResponseEntity.ok(ApiResponse.ok("Team removed by admin", null));
    }

    @DeleteMapping("/matches/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMatch(@PathVariable Long id) {
        matchService.deleteMatch(id);
        return ResponseEntity.ok(ApiResponse.ok("Match removed by admin", null));
    }

    @DeleteMapping("/tournaments/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTournament(@PathVariable Long id) {
        tournamentService.deleteTournament(id);
        return ResponseEntity.ok(ApiResponse.ok("Tournament removed by admin", null));
    }
}

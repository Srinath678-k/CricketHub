package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSquadDtos.LeadershipRequest;
import com.crickethub.dto.TeamSquadDtos.SquadMemberRequest;
import com.crickethub.dto.TeamSquadDtos.TeamStatusRequest;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.service.TeamService;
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
                        @RequestParam(required = false) Boolean activeOnly,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        @RequestParam(defaultValue = "name") String sortBy,
                        @RequestParam(defaultValue = "asc") String sortDir) {
                return ResponseEntity.ok(
                                ApiResponse.ok(
                                                "Teams retrieved successfully",
                                                teamService.getTeams(search, country, format, activeOnly, page, size,
                                                                sortBy, sortDir)));
        }

        @GetMapping("/{id}")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> getTeamById(@PathVariable Long id) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team retrieved successfully", teamService.getTeamById(id)));
        }

        @PostMapping
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> createTeam(
                        Authentication authentication,
                        @Valid @RequestBody TeamRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Team created successfully",
                                                teamService.createTeam(request, authentication)));
        }

        @PutMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> updateTeam(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody TeamRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team updated successfully",
                                                teamService.updateTeam(id, request, authentication)));
        }

        @PatchMapping("/{id}/status")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> setTeamStatus(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody TeamStatusRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team status updated", teamService.setTeamStatus(id, request.active(), authentication)));
        }

        @DeleteMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<ApiResponse<Void>> deleteTeam(
                        Authentication authentication,
                        @PathVariable Long id) {
                teamService.deleteTeam(id, authentication);
                return ResponseEntity.ok(ApiResponse.ok("Team deleted successfully", null));
        }

        @GetMapping("/{id}/squad")
        public ResponseEntity<ApiResponse<List<PlayerSummaryDto>>> getTeamSquad(
                        @PathVariable Long id,
                        @RequestParam(required = false) String search,
                        @RequestParam(required = false) String role) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team squad retrieved", teamService.getSquad(id, search, role)));
        }

        @PostMapping("/{id}/squad")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> addSquadMember(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody SquadMemberRequest request) {
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok("Player added to squad",
                                                teamService.addSquadMember(id, request, authentication)));
        }

        @DeleteMapping("/{id}/squad/{playerId}")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> removeSquadMember(
                        Authentication authentication,
                        @PathVariable Long id,
                        @PathVariable Long playerId) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Player removed from squad",
                                                teamService.removeSquadMember(id, playerId, authentication)));
        }

        @PutMapping("/{id}/leadership")
        public ResponseEntity<ApiResponse<TeamSummaryDto>> assignLeadership(
                        Authentication authentication,
                        @PathVariable Long id,
                        @Valid @RequestBody LeadershipRequest request) {
                return ResponseEntity.ok(
                                ApiResponse.ok("Team leadership updated",
                                                teamService.assignLeadership(id, request, authentication)));
        }
}

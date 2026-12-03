package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.FollowingSummaryDto;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.FollowService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserFollowController {

    private final FollowService followService;
    private final UserRepository userRepository;

    public UserFollowController(FollowService followService, UserRepository userRepository) {
        this.followService = followService;
        this.userRepository = userRepository;
    }

    @GetMapping("/following")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> getFollowing(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Following list retrieved", followService.getFollowing(user.getId()))
        );
    }

    @PostMapping("/follow/teams/{teamId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> followTeam(
        Authentication authentication,
        @PathVariable Long teamId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Team followed", followService.followTeam(user.getId(), teamId))
        );
    }

    @DeleteMapping("/follow/teams/{teamId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> unfollowTeam(
        Authentication authentication,
        @PathVariable Long teamId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Team unfollowed", followService.unfollowTeam(user.getId(), teamId))
        );
    }

    @PostMapping("/follow/players/{playerId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> followPlayer(
        Authentication authentication,
        @PathVariable Long playerId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Player followed", followService.followPlayer(user.getId(), playerId))
        );
    }

    @DeleteMapping("/follow/players/{playerId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> unfollowPlayer(
        Authentication authentication,
        @PathVariable Long playerId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Player unfollowed", followService.unfollowPlayer(user.getId(), playerId))
        );
    }

    @PostMapping("/follow/tournaments/{tournamentId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> followTournament(
        Authentication authentication,
        @PathVariable Long tournamentId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Tournament followed", followService.followTournament(user.getId(), tournamentId))
        );
    }

    @DeleteMapping("/follow/tournaments/{tournamentId}")
    public ResponseEntity<ApiResponse<FollowingSummaryDto>> unfollowTournament(
        Authentication authentication,
        @PathVariable Long tournamentId
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Tournament unfollowed", followService.unfollowTournament(user.getId(), tournamentId))
        );
    }

    private User resolveUser(Authentication authentication) {
        return userRepository.findByIdentifier(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}

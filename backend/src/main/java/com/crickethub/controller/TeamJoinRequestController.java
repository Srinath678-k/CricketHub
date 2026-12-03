package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.TeamJoinRequestDto;
import com.crickethub.service.TeamJoinRequestService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TeamJoinRequestController {

    private final TeamJoinRequestService joinRequestService;

    public TeamJoinRequestController(TeamJoinRequestService joinRequestService) {
        this.joinRequestService = joinRequestService;
    }

    @PostMapping("/teams/{teamId}/join-requests")
    public ResponseEntity<ApiResponse<TeamJoinRequestDto>> submitJoinRequest(
        Authentication authentication,
        @PathVariable Long teamId,
        @Valid @RequestBody(required = false) TeamJoinRequestDto.CreateJoinRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Join request submitted", joinRequestService.submitJoinRequest(teamId, request, authentication)));
    }

    @GetMapping("/teams/{teamId}/join-requests")
    public ResponseEntity<ApiResponse<List<TeamJoinRequestDto>>> getTeamJoinRequests(
        Authentication authentication,
        @PathVariable Long teamId
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Team join requests retrieved", joinRequestService.getTeamJoinRequests(teamId, authentication))
        );
    }

    @PutMapping("/join-requests/{requestId}/approve")
    public ResponseEntity<ApiResponse<TeamJoinRequestDto>> approveRequest(
        Authentication authentication,
        @PathVariable Long requestId
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Join request approved", joinRequestService.approveJoinRequest(requestId, authentication))
        );
    }

    @PutMapping("/join-requests/{requestId}/reject")
    public ResponseEntity<ApiResponse<TeamJoinRequestDto>> rejectRequest(
        Authentication authentication,
        @PathVariable Long requestId
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Join request rejected", joinRequestService.rejectJoinRequest(requestId, authentication))
        );
    }

    @GetMapping("/me/join-requests")
    public ResponseEntity<ApiResponse<List<TeamJoinRequestDto>>> getMyJoinRequests(Authentication authentication) {
        return ResponseEntity.ok(
            ApiResponse.ok("Your join requests retrieved", joinRequestService.getMyJoinRequests(authentication))
        );
    }

    @DeleteMapping("/join-requests/{requestId}")
    public ResponseEntity<ApiResponse<Void>> cancelJoinRequest(
        Authentication authentication,
        @PathVariable Long requestId
    ) {
        joinRequestService.cancelJoinRequest(requestId, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Join request cancelled", null));
    }
}

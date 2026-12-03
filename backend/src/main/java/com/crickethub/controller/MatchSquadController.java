package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.MatchAvailabilityDto;
import com.crickethub.dto.PlayingXiDto;
import com.crickethub.service.MatchAvailabilityService;
import com.crickethub.service.PlayingXiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchSquadController {

    private final MatchAvailabilityService availabilityService;
    private final PlayingXiService playingXiService;

    public MatchSquadController(
        MatchAvailabilityService availabilityService,
        PlayingXiService playingXiService
    ) {
        this.availabilityService = availabilityService;
        this.playingXiService = playingXiService;
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<MatchAvailabilityDto>> updateAvailability(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody MatchAvailabilityDto.UpdateAvailabilityRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match availability updated", availabilityService.updateAvailability(id, request, authentication))
        );
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<List<MatchAvailabilityDto>>> getAvailability(
        Authentication authentication,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Match availability retrieved", availabilityService.getMatchAvailability(id, authentication))
        );
    }

    @PutMapping("/{id}/playing-xi")
    public ResponseEntity<ApiResponse<PlayingXiDto>> setPlayingXi(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody PlayingXiDto.SetPlayingXiRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Playing XI saved", playingXiService.setPlayingXi(id, request, authentication))
        );
    }

    @GetMapping("/{id}/playing-xi")
    public ResponseEntity<ApiResponse<List<PlayingXiDto>>> getPlayingXi(@PathVariable Long id) {
        return ResponseEntity.ok(
            ApiResponse.ok("Playing XI retrieved", playingXiService.getPlayingXi(id))
        );
    }
}

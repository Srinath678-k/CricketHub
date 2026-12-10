package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.BallDeliveryDto;
import com.crickethub.dto.LiveScoreDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.ScorecardDto;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.service.AccessControlService;
import com.crickethub.service.LiveScoringService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ScoringController {

    private final LiveScoringService scoringService;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final AccessControlService accessControl;

    public ScoringController(
        LiveScoringService scoringService,
        MatchRepository matchRepository,
        InningsRepository inningsRepository,
        AccessControlService accessControl
    ) {
        this.scoringService = scoringService;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.accessControl = accessControl;
    }

    @PostMapping("/matches/{matchId}/innings/start")
    public ResponseEntity<ApiResponse<LiveScoreDto>> startInnings(
        Authentication authentication,
        @PathVariable Long matchId,
        @Valid @RequestBody StartInningsRequest request
    ) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));
        accessControl.assertMatchScoringAuthorized(match, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Innings started", scoringService.startInnings(matchId, request)));
    }

    @PostMapping("/innings/{inningsId}/deliveries")
    public ResponseEntity<ApiResponse<LiveScoreDto>> recordDelivery(
        Authentication authentication,
        @PathVariable Long inningsId,
        @Valid @RequestBody RecordDeliveryRequest request
    ) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        accessControl.assertMatchScoringAuthorized(innings.getMatch(), authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Delivery recorded", scoringService.recordDelivery(inningsId, request))
        );
    }

    @PatchMapping("/innings/{inningsId}/active-players")
    public ResponseEntity<ApiResponse<LiveScoreDto>> updateActivePlayers(
        Authentication authentication,
        @PathVariable Long inningsId,
        @RequestBody Map<String, Long> body
    ) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        accessControl.assertMatchScoringAuthorized(innings.getMatch(), authentication);
        Long nextBatterId = body != null ? body.get("nextBatterId") : null;
        Long nextBowlerId = body != null ? body.get("nextBowlerId") : null;
        return ResponseEntity.ok(
            ApiResponse.ok("Active players updated", scoringService.updateActivePlayers(inningsId, nextBatterId, nextBowlerId))
        );
    }

    @PostMapping("/innings/{inningsId}/undo")
    public ResponseEntity<ApiResponse<LiveScoreDto>> undoDelivery(
        Authentication authentication,
        @PathVariable Long inningsId
    ) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        accessControl.assertMatchScoringAuthorized(innings.getMatch(), authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Last delivery undone", scoringService.undoLastDelivery(inningsId))
        );
    }

    @GetMapping("/matches/{matchId}/live-score")
    public ResponseEntity<ApiResponse<LiveScoreDto>> getLiveScore(@PathVariable Long matchId) {
        return ResponseEntity.ok(
            ApiResponse.ok("Live score retrieved", scoringService.getLiveScore(matchId))
        );
    }

    @GetMapping("/innings/{inningsId}/scorecard")
    public ResponseEntity<ApiResponse<ScorecardDto>> getScorecard(@PathVariable Long inningsId) {
        return ResponseEntity.ok(
            ApiResponse.ok("Scorecard retrieved", scoringService.getScorecard(inningsId))
        );
    }

    @GetMapping("/innings/{inningsId}/deliveries")
    public ResponseEntity<ApiResponse<List<BallDeliveryDto>>> getDeliveries(@PathVariable Long inningsId) {
        return ResponseEntity.ok(
            ApiResponse.ok("Deliveries retrieved", scoringService.getDeliveries(inningsId))
        );
    }

    @PostMapping("/innings/{inningsId}/complete")
    public ResponseEntity<ApiResponse<LiveScoreDto>> completeInnings(
        Authentication authentication,
        @PathVariable Long inningsId
    ) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        accessControl.assertMatchScoringAuthorized(innings.getMatch(), authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Innings completed", scoringService.completeInnings(inningsId))
        );
    }

    @PostMapping("/matches/{matchId}/complete")
    public ResponseEntity<ApiResponse<LiveScoreDto>> completeMatch(
        Authentication authentication,
        @PathVariable Long matchId
    ) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));
        accessControl.assertMatchScoringAuthorized(match, authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Match completed", scoringService.completeMatch(matchId))
        );
    }
}

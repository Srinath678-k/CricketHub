package com.crickethub.service;

import com.crickethub.dto.BallDeliveryDto;
import com.crickethub.dto.LiveScoreDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.ScorecardDto;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.BallDelivery;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.MatchPlayingXi;
import com.crickethub.entity.Player;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.entity.Team;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.BallDeliveryRepository;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchPlayingXiRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class LiveScoringService {

    private static final Set<String> BOWLER_WICKET_TYPES = Set.of(
        "BOWLED", "CAUGHT", "LBW", "STUMPED", "HIT_WICKET"
    );
    private static final Set<String> ALLOWED_EXTRA_TYPES = Set.of(
        "NONE", "WIDE", "NO_BALL", "BYE", "LEG_BYE"
    );
    private static final Set<String> ALLOWED_WICKET_TYPES = Set.of(
        "BOWLED", "CAUGHT", "LBW", "RUN_OUT", "STUMPED", "HIT_WICKET", "RETIRED_HURT", "OBSTRUCTING_THE_FIELD"
    );

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final InningsRepository inningsRepository;
    private final BallDeliveryRepository deliveryRepository;
    private final PlayerInningsStatsRepository statsRepository;
    private final MatchPlayingXiRepository playingXiRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RankingService rankingService;
    private final NotificationService notificationService;
    private final TournamentStandingsService tournamentStandingsService;

    public LiveScoringService(
        MatchRepository matchRepository,
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        InningsRepository inningsRepository,
        BallDeliveryRepository deliveryRepository,
        PlayerInningsStatsRepository statsRepository,
        MatchPlayingXiRepository playingXiRepository,
        SimpMessagingTemplate messagingTemplate,
        RankingService rankingService,
        NotificationService notificationService,
        TournamentStandingsService tournamentStandingsService
    ) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.statsRepository = statsRepository;
        this.playingXiRepository = playingXiRepository;
        this.messagingTemplate = messagingTemplate;
        this.rankingService = rankingService;
        this.notificationService = notificationService;
        this.tournamentStandingsService = tournamentStandingsService;
    }

    @Transactional
    public LiveScoreDto startInnings(Long matchId, StartInningsRequest req) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        if ("COMPLETED".equalsIgnoreCase(match.getStatus()) || "ABANDONED".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalArgumentException("Cannot start innings for a completed or abandoned match");
        }

        if (req.battingTeamId().equals(req.bowlingTeamId())) {
            throw new IllegalArgumentException("Batting and bowling teams must be different");
        }

        Long team1Id = match.getTeam1() != null ? match.getTeam1().getId() : null;
        Long team2Id = match.getTeam2() != null ? match.getTeam2().getId() : null;
        boolean validTeams = (req.battingTeamId().equals(team1Id) && req.bowlingTeamId().equals(team2Id))
            || (req.battingTeamId().equals(team2Id) && req.bowlingTeamId().equals(team1Id));
        if (!validTeams) {
            throw new IllegalArgumentException("Batting and bowling teams must belong to this match");
        }

        if (req.strikerId() != null && req.strikerId().equals(req.nonStrikerId())) {
            throw new IllegalArgumentException("Striker and non-striker must be different players");
        }

        List<Innings> existing = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        int maxInnings = "TEST".equalsIgnoreCase(match.getFormat()) ? 4 : 2;
        if (existing.size() >= maxInnings) {
            throw new IllegalArgumentException("Maximum innings limit reached for " + match.getFormat());
        }

        boolean anyInProgress = existing.stream().anyMatch(i -> "IN_PROGRESS".equalsIgnoreCase(i.getStatus()));
        if (anyInProgress) {
            throw new IllegalArgumentException("Complete the active innings before starting the next innings");
        }

        Team battingTeam = teamRepository.findById(req.battingTeamId())
            .orElseThrow(() -> new ResourceNotFoundException("Batting team not found"));
        Team bowlingTeam = teamRepository.findById(req.bowlingTeamId())
            .orElseThrow(() -> new ResourceNotFoundException("Bowling team not found"));

        int nextNumber = existing.size() + 1;
        Innings innings = new Innings();
        innings.setMatch(match);
        innings.setBattingTeam(battingTeam);
        innings.setBowlingTeam(bowlingTeam);
        innings.setInningsNumber(nextNumber);
        innings.setOversLimit(match.getOvers() != null ? match.getOvers() : resolveDefaultOvers(match.getFormat()));
        innings.setStatus("IN_PROGRESS");

        if (nextNumber == 2 && !existing.isEmpty()) {
            innings.setTargetRuns(existing.get(0).getTotalRuns() + 1);
        }

        if (req.strikerId() != null) {
            Player striker = findPlayer(req.strikerId());
            assertPlayerEligibleForTeam(striker, battingTeam, "Striker");
            innings.setStriker(striker);
        }
        if (req.nonStrikerId() != null) {
            Player nonStriker = findPlayer(req.nonStrikerId());
            assertPlayerEligibleForTeam(nonStriker, battingTeam, "Non-striker");
            innings.setNonStriker(nonStriker);
        }
        if (req.bowlerId() != null) {
            Player bowler = findPlayer(req.bowlerId());
            assertPlayerEligibleForTeam(bowler, bowlingTeam, "Bowler");
            assertBowlerInPlayingXiIfConfigured(match, bowlingTeam, bowler);
            innings.setCurrentBowler(bowler);
        }

        Innings saved = inningsRepository.save(innings);

        if (saved.getStriker() != null) getOrCreateStats(saved, saved.getStriker(), 1);
        if (saved.getNonStriker() != null) getOrCreateStats(saved, saved.getNonStriker(), 2);
        if (saved.getCurrentBowler() != null) getOrCreateStats(saved, saved.getCurrentBowler(), null);

        boolean newlyLive = !"LIVE".equalsIgnoreCase(match.getStatus());
        match.setStatus("LIVE");
        matchRepository.save(match);
        if (newlyLive) {
            notificationService.notifyMatchStarted(match);
        }

        LiveScoreDto dto = buildLiveScore(match, saved);
        broadcastScore(matchId, dto);
        return dto;
    }

    @Transactional
    public LiveScoreDto recordDelivery(Long inningsId, RecordDeliveryRequest req) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));

        if (!"IN_PROGRESS".equalsIgnoreCase(innings.getStatus())) {
            throw new IllegalArgumentException("Innings is already completed");
        }

        Match match = innings.getMatch();
        String clientDeliveryId = req.clientDeliveryId() != null && !req.clientDeliveryId().isBlank()
            ? req.clientDeliveryId().trim()
            : null;
        if (clientDeliveryId != null) {
            var existing = deliveryRepository.findByInningsIdAndClientDeliveryId(inningsId, clientDeliveryId);
            if (existing.isPresent()) {
                return buildLiveScore(match, innings);
            }
        }

        if ("COMPLETED".equalsIgnoreCase(match.getStatus()) || "ABANDONED".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalArgumentException("Match is already completed or abandoned");
        }

        int currentSeq = deliveryRepository.findTopByInningsIdOrderBySequenceNumberDesc(inningsId)
            .map(BallDelivery::getSequenceNumber)
            .orElse(0);
        int nextSeq = currentSeq + 1;

        if (req.expectedSequenceNumber() != null && !req.expectedSequenceNumber().equals(nextSeq)) {
            throw new IllegalArgumentException("Duplicate or out-of-order delivery sequence");
        }

        String extraType = req.extraType() != null && !req.extraType().isBlank()
            ? req.extraType().trim().toUpperCase()
            : "NONE";
        if (!ALLOWED_EXTRA_TYPES.contains(extraType)) {
            throw new IllegalArgumentException("Unsupported extra type: " + req.extraType());
        }
        int batRuns = req.runsScored() != null ? req.runsScored() : 0;
        int extraRunsInput = req.extraRuns() != null ? req.extraRuns() : 0;

        boolean isLegal = !"WIDE".equals(extraType) && !"NO_BALL".equals(extraType);
        int overNumber = innings.getTotalLegalBalls() / 6;
        int ballNumber = isLegal ? (innings.getTotalLegalBalls() % 6) + 1 : (innings.getTotalLegalBalls() % 6);

        Player striker = innings.getStriker();
        Player nonStriker = innings.getNonStriker();
        Player bowler = innings.getCurrentBowler();

        PlayerInningsStats strikerStats = striker != null ? getOrCreateStats(innings, striker, null) : null;
        if (strikerStats != null && strikerStats.isOut()) {
            throw new IllegalArgumentException("Current striker is already dismissed");
        }
        int prevStrikerRuns = strikerStats != null ? strikerStats.getRuns() : 0;
        PlayerInningsStats bowlerStats = bowler != null ? getOrCreateStats(innings, bowler, null) : null;

        int previousOverRuns = innings.getCurrentOverRuns();
        int totalRunsAdded = 0;
        int actualExtraRuns = 0;
        int rotationRuns = 0;

        switch (extraType) {
            case "WIDE" -> {
                actualExtraRuns = 1 + extraRunsInput;
                totalRunsAdded = actualExtraRuns;
                innings.setWides(innings.getWides() + actualExtraRuns);
                innings.setTotalExtras(innings.getTotalExtras() + actualExtraRuns);
                innings.setCurrentOverRuns(innings.getCurrentOverRuns() + actualExtraRuns);
                if (bowlerStats != null) {
                    bowlerStats.setRunsConceded(bowlerStats.getRunsConceded() + actualExtraRuns);
                }
                rotationRuns = extraRunsInput;
            }
            case "NO_BALL" -> {
                actualExtraRuns = 1;
                totalRunsAdded = 1 + batRuns;
                innings.setNoBalls(innings.getNoBalls() + 1);
                innings.setTotalExtras(innings.getTotalExtras() + 1);
                innings.setCurrentOverRuns(innings.getCurrentOverRuns() + totalRunsAdded);
                if (strikerStats != null && batRuns > 0) {
                    strikerStats.setRuns(strikerStats.getRuns() + batRuns);
                    if (batRuns == 4) strikerStats.setFours(strikerStats.getFours() + 1);
                    if (batRuns == 6) strikerStats.setSixes(strikerStats.getSixes() + 1);
                }
                if (bowlerStats != null) {
                    bowlerStats.setRunsConceded(bowlerStats.getRunsConceded() + totalRunsAdded);
                }
                rotationRuns = batRuns;
            }
            case "BYE" -> {
                actualExtraRuns = Math.max(1, extraRunsInput);
                totalRunsAdded = actualExtraRuns;
                innings.setByes(innings.getByes() + actualExtraRuns);
                innings.setTotalExtras(innings.getTotalExtras() + actualExtraRuns);
                innings.setTotalLegalBalls(innings.getTotalLegalBalls() + 1);
                if (strikerStats != null) strikerStats.setBallsFaced(strikerStats.getBallsFaced() + 1);
                if (bowlerStats != null) bowlerStats.setBallsBowled(bowlerStats.getBallsBowled() + 1);
                rotationRuns = actualExtraRuns;
            }
            case "LEG_BYE" -> {
                actualExtraRuns = Math.max(1, extraRunsInput);
                totalRunsAdded = actualExtraRuns;
                innings.setLegByes(innings.getLegByes() + actualExtraRuns);
                innings.setTotalExtras(innings.getTotalExtras() + actualExtraRuns);
                innings.setTotalLegalBalls(innings.getTotalLegalBalls() + 1);
                if (strikerStats != null) strikerStats.setBallsFaced(strikerStats.getBallsFaced() + 1);
                if (bowlerStats != null) bowlerStats.setBallsBowled(bowlerStats.getBallsBowled() + 1);
                rotationRuns = actualExtraRuns;
            }
            default -> {
                extraType = "NONE";
                totalRunsAdded = batRuns;
                innings.setTotalLegalBalls(innings.getTotalLegalBalls() + 1);
                innings.setCurrentOverRuns(innings.getCurrentOverRuns() + batRuns);
                if (strikerStats != null) {
                    strikerStats.setRuns(strikerStats.getRuns() + batRuns);
                    strikerStats.setBallsFaced(strikerStats.getBallsFaced() + 1);
                    if (batRuns == 4) strikerStats.setFours(strikerStats.getFours() + 1);
                    if (batRuns == 6) strikerStats.setSixes(strikerStats.getSixes() + 1);
                }
                if (bowlerStats != null) {
                    bowlerStats.setBallsBowled(bowlerStats.getBallsBowled() + 1);
                    bowlerStats.setRunsConceded(bowlerStats.getRunsConceded() + batRuns);
                }
                rotationRuns = batRuns;
            }
        }

        innings.setTotalRuns(innings.getTotalRuns() + totalRunsAdded);

        Player dismissedPlayer = null;
        Player fielder = null;
        Player assistFielder = null;
        String wicketType = null;
        if (req.wicket()) {
            wicketType = req.wicketType() != null && !req.wicketType().isBlank()
                ? req.wicketType().trim().toUpperCase()
                : "BOWLED";
            if (!ALLOWED_WICKET_TYPES.contains(wicketType)) {
                throw new IllegalArgumentException("Unsupported dismissal type: " + wicketType);
            }
            if ("WIDE".equals(extraType) && ("BOWLED".equals(wicketType) || "LBW".equals(wicketType) || "CAUGHT".equals(wicketType))) {
                throw new IllegalArgumentException(wicketType + " is not a valid dismissal on a wide delivery");
            }
            if ("NO_BALL".equals(extraType) && ("BOWLED".equals(wicketType) || "LBW".equals(wicketType) || "CAUGHT".equals(wicketType) || "STUMPED".equals(wicketType))) {
                throw new IllegalArgumentException(wicketType + " is not a valid dismissal on a no-ball");
            }

            if (req.fielderId() != null) {
                if (!"CAUGHT".equals(wicketType) && !"RUN_OUT".equals(wicketType) && !"STUMPED".equals(wicketType)) {
                    throw new IllegalArgumentException(wicketType + " dismissal does not involve a fielder");
                }
                fielder = findPlayer(req.fielderId());
                assertPlayerInTeam(fielder, innings.getBowlingTeam(), "Fielder");
            }
            if (req.assistFielderId() != null) {
                if (!"RUN_OUT".equals(wicketType)) {
                    throw new IllegalArgumentException("Assist fielder is only supported for RUN_OUT dismissals");
                }
                if (req.fielderId() != null && req.fielderId().equals(req.assistFielderId())) {
                    throw new IllegalArgumentException("Primary fielder and assist fielder must be different players");
                }
                assistFielder = findPlayer(req.assistFielderId());
                assertPlayerInTeam(assistFielder, innings.getBowlingTeam(), "Assist fielder");
            }

            dismissedPlayer = req.dismissedPlayerId() != null
                ? findPlayer(req.dismissedPlayerId())
                : striker;

            if (dismissedPlayer != null && striker != null && nonStriker != null
                && !dismissedPlayer.getId().equals(striker.getId())
                && !dismissedPlayer.getId().equals(nonStriker.getId())) {
                throw new IllegalArgumentException("Dismissed batter must be one of the active batters");
            }

            boolean isRetiredHurt = "RETIRED_HURT".equals(wicketType);
            if (dismissedPlayer != null) {
                PlayerInningsStats outStats = getOrCreateStats(innings, dismissedPlayer, null);
                if (outStats.isOut()) {
                    throw new IllegalArgumentException("Selected batter is already dismissed");
                }
                if (isRetiredHurt) {
                    outStats.setDismissalText("retired hurt");
                } else {
                    outStats.setOut(true);
                    outStats.setDismissalText(formatDismissal(wicketType, bowler));
                }
                statsRepository.save(outStats);
            }
            if (!isRetiredHurt) {
                innings.setTotalWickets(innings.getTotalWickets() + 1);
                if (bowlerStats != null && BOWLER_WICKET_TYPES.contains(wicketType)) {
                    bowlerStats.setWicketsTaken(bowlerStats.getWicketsTaken() + 1);
                }
            }

            if (req.nextBatterId() != null && innings.getTotalWickets() < 10) {
                Player nextBatter = findPlayer(req.nextBatterId());
                assertPlayerEligibleForTeam(nextBatter, innings.getBattingTeam(), "Next batter");
                PlayerInningsStats nextStats = getOrCreateStats(innings, nextBatter, innings.getTotalWickets() + 2);
                if (nextStats.isOut()) {
                    throw new IllegalArgumentException("Next batter is already dismissed");
                }
                boolean replacingNonStriker = dismissedPlayer != null && nonStriker != null
                    && dismissedPlayer.getId().equals(nonStriker.getId());
                Player remainingBatter = replacingNonStriker ? striker : nonStriker;
                if (remainingBatter != null && remainingBatter.getId().equals(nextBatter.getId())) {
                    throw new IllegalArgumentException("Next batter is already batting at the other end");
                }
                if (replacingNonStriker) {
                    innings.setNonStriker(nextBatter);
                } else {
                    innings.setStriker(nextBatter);
                }
            }
        }

        if (strikerStats != null) statsRepository.save(strikerStats);

        // Rotate strike on odd runs
        if (rotationRuns % 2 == 1) {
            swapStrike(innings);
        }

        // Over completion
        boolean maidenAwarded = false;
        if (isLegal && innings.getTotalLegalBalls() > 0 && innings.getTotalLegalBalls() % 6 == 0) {
            if (bowlerStats != null && innings.getCurrentOverRuns() == 0) {
                bowlerStats.setMaidens(bowlerStats.getMaidens() + 1);
                maidenAwarded = true;
            }
            innings.setCurrentOverRuns(0);
            swapStrike(innings);
            if (req.nextBowlerId() != null) {
                Player nextBowler = findPlayer(req.nextBowlerId());
                assertPlayerEligibleForTeam(nextBowler, innings.getBowlingTeam(), "Next bowler");
                assertBowlerInPlayingXiIfConfigured(match, innings.getBowlingTeam(), nextBowler);
                if (bowler != null && nextBowler.getId().equals(bowler.getId())) {
                    throw new IllegalArgumentException("The same bowler cannot bowl consecutive overs");
                }
                PlayerInningsStats nextBowlerStats = getOrCreateStats(innings, nextBowler, null);
                Integer maxOvers = resolveMaxBowlerOvers(match.getFormat(), innings.getOversLimit());
                if (maxOvers != null && nextBowlerStats.getBallsBowled() >= maxOvers * 6) {
                    throw new IllegalArgumentException(
                        nextBowler.getFullName() + " has completed the maximum " + maxOvers + " overs allowed"
                    );
                }
                innings.setCurrentBowler(nextBowler);
            }
        }

        if (bowlerStats != null) statsRepository.save(bowlerStats);

        // Check automatic innings completion
        if (innings.getTotalWickets() >= 10
            || innings.getTotalLegalBalls() >= innings.getOversLimit() * 6
            || (innings.getTargetRuns() != null && innings.getTotalRuns() >= innings.getTargetRuns())) {
            innings.setStatus("COMPLETED");
        }

        BallDelivery delivery = new BallDelivery();
        delivery.setInnings(innings);
        delivery.setSequenceNumber(nextSeq);
        delivery.setOverNumber(overNumber);
        delivery.setBallNumber(ballNumber);
        delivery.setStriker(striker);
        delivery.setNonStriker(nonStriker);
        delivery.setBowler(bowler);
        delivery.setRunsScored(batRuns);
        delivery.setExtraType(extraType);
        delivery.setExtraRuns(actualExtraRuns);
        delivery.setWicket(req.wicket());
        delivery.setWicketType(wicketType);
        delivery.setDismissedPlayer(dismissedPlayer);
        delivery.setFielder(fielder);
        delivery.setAssistFielder(assistFielder);
        delivery.setLegalDelivery(isLegal);
        delivery.setPreviousOverRuns(previousOverRuns);
        delivery.setMaidenAwarded(maidenAwarded);
        delivery.setClientDeliveryId(clientDeliveryId);
        delivery.setDeliveredAt(Instant.now());
        delivery.setCommentary(
            req.commentary() != null && !req.commentary().isBlank()
                ? req.commentary().trim()
                : buildCommentary(bowler, striker, batRuns, extraType, actualExtraRuns, req.wicket(), wicketType, dismissedPlayer)
        );

        deliveryRepository.save(delivery);
        Innings savedInnings = inningsRepository.save(innings);

        if (req.wicket()) {
            notificationService.notifyWicket(
                match,
                savedInnings.getId(),
                nextSeq,
                dismissedPlayer,
                bowler,
                wicketType,
                savedInnings.getTotalRuns(),
                savedInnings.getTotalWickets()
            );
        }
        if (("NONE".equals(extraType) || "NO_BALL".equals(extraType)) && (batRuns == 4 || batRuns == 6)) {
            notificationService.notifyBoundary(match, savedInnings.getId(), nextSeq, striker, batRuns);
        }
        if (strikerStats != null) {
            if (prevStrikerRuns < 100 && strikerStats.getRuns() >= 100) {
                notificationService.notifyBatterMilestone(match, savedInnings.getId(), striker, strikerStats.getRuns(), true);
            } else if (prevStrikerRuns < 50 && strikerStats.getRuns() >= 50) {
                notificationService.notifyBatterMilestone(match, savedInnings.getId(), striker, strikerStats.getRuns(), false);
            }
        }
        if (isLegal && savedInnings.getTotalLegalBalls() > 0 && savedInnings.getTotalLegalBalls() % 6 == 0) {
            notificationService.notifyOverCompleted(
                match,
                savedInnings.getId(),
                savedInnings.getTotalLegalBalls() / 6,
                savedInnings.getTotalRuns(),
                savedInnings.getTotalWickets(),
                bowler
            );
        }
        if ("COMPLETED".equalsIgnoreCase(savedInnings.getStatus())) {
            notificationService.notifyInningsCompleted(
                match,
                savedInnings.getId(),
                savedInnings.getInningsNumber(),
                savedInnings.getBattingTeam().getName(),
                savedInnings.getTotalRuns(),
                savedInnings.getTotalWickets(),
                savedInnings.getOversCompletedFormatted()
            );
        }

        LiveScoreDto dto = buildLiveScore(match, savedInnings);
        broadcastScore(match.getId(), dto);
        return dto;
    }

    @Transactional
    public LiveScoreDto updateActivePlayers(Long inningsId, Long nextBatterId, Long nextBowlerId) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        if (!"IN_PROGRESS".equalsIgnoreCase(innings.getStatus())) {
            throw new IllegalArgumentException("Innings is already completed");
        }
        Match match = innings.getMatch();

        if (nextBatterId != null) {
            Player nextBatter = findPlayer(nextBatterId);
            assertPlayerEligibleForTeam(nextBatter, innings.getBattingTeam(), "Next batter");
            PlayerInningsStats nextStats = getOrCreateStats(innings, nextBatter, innings.getTotalWickets() + 2);
            if (nextStats.isOut()) {
                throw new IllegalArgumentException("Next batter is already dismissed");
            }
            Player currentStriker = innings.getStriker();
            Player currentNonStriker = innings.getNonStriker();
            boolean strikerOut = currentStriker != null && statsRepository
                .findByInningsIdAndPlayerId(inningsId, currentStriker.getId())
                .map(PlayerInningsStats::isOut)
                .orElse(false);
            boolean nonStrikerOut = currentNonStriker != null && statsRepository
                .findByInningsIdAndPlayerId(inningsId, currentNonStriker.getId())
                .map(PlayerInningsStats::isOut)
                .orElse(false);

            if (nonStrikerOut && !strikerOut) {
                if (currentStriker != null && currentStriker.getId().equals(nextBatter.getId())) {
                    throw new IllegalArgumentException("Next batter is already batting at the other end");
                }
                innings.setNonStriker(nextBatter);
            } else {
                if (currentNonStriker != null && currentNonStriker.getId().equals(nextBatter.getId())) {
                    throw new IllegalArgumentException("Next batter is already batting at the other end");
                }
                innings.setStriker(nextBatter);
            }
        }

        if (nextBowlerId != null) {
            Player nextBowler = findPlayer(nextBowlerId);
            assertPlayerEligibleForTeam(nextBowler, innings.getBowlingTeam(), "Next bowler");
            assertBowlerInPlayingXiIfConfigured(match, innings.getBowlingTeam(), nextBowler);
            Player currentBowler = innings.getCurrentBowler();
            if (currentBowler != null && currentBowler.getId().equals(nextBowler.getId())
                && innings.getTotalLegalBalls() > 0 && innings.getTotalLegalBalls() % 6 == 0) {
                throw new IllegalArgumentException("The same bowler cannot bowl consecutive overs");
            }
            PlayerInningsStats nextBowlerStats = getOrCreateStats(innings, nextBowler, null);
            Integer maxOvers = resolveMaxBowlerOvers(match.getFormat(), innings.getOversLimit());
            if (maxOvers != null && nextBowlerStats.getBallsBowled() >= maxOvers * 6) {
                throw new IllegalArgumentException(
                    nextBowler.getFullName() + " has already reached the maximum " + maxOvers + " overs limit"
                );
            }
            innings.setCurrentBowler(nextBowler);
        }

        Innings saved = inningsRepository.save(innings);
        LiveScoreDto dto = buildLiveScore(match, saved);
        broadcastScore(match.getId(), dto);
        return dto;
    }

    @Transactional
    public LiveScoreDto undoLastDelivery(Long inningsId) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));

        Match match = innings.getMatch();
        if ("COMPLETED".equalsIgnoreCase(match.getStatus()) || "ABANDONED".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalArgumentException("Cannot undo deliveries after a match is completed or abandoned");
        }

        BallDelivery last = deliveryRepository.findTopByInningsIdOrderBySequenceNumberDesc(inningsId)
            .orElseThrow(() -> new IllegalArgumentException("No deliveries available to undo"));

        int totalToRevert = last.getRunsScored() + last.getExtraRuns();
        innings.setTotalRuns(Math.max(0, innings.getTotalRuns() - totalToRevert));
        innings.setCurrentOverRuns(last.getPreviousOverRuns());

        if (last.isLegalDelivery()) {
            innings.setTotalLegalBalls(Math.max(0, innings.getTotalLegalBalls() - 1));
        }

        switch (last.getExtraType()) {
            case "WIDE" -> {
                innings.setWides(Math.max(0, innings.getWides() - last.getExtraRuns()));
                innings.setTotalExtras(Math.max(0, innings.getTotalExtras() - last.getExtraRuns()));
            }
            case "NO_BALL" -> {
                innings.setNoBalls(Math.max(0, innings.getNoBalls() - last.getExtraRuns()));
                innings.setTotalExtras(Math.max(0, innings.getTotalExtras() - last.getExtraRuns()));
            }
            case "BYE" -> {
                innings.setByes(Math.max(0, innings.getByes() - last.getExtraRuns()));
                innings.setTotalExtras(Math.max(0, innings.getTotalExtras() - last.getExtraRuns()));
            }
            case "LEG_BYE" -> {
                innings.setLegByes(Math.max(0, innings.getLegByes() - last.getExtraRuns()));
                innings.setTotalExtras(Math.max(0, innings.getTotalExtras() - last.getExtraRuns()));
            }
            default -> {}
        }

        if (last.getStriker() != null) {
            PlayerInningsStats sStats = getOrCreateStats(innings, last.getStriker(), null);
            if ("NONE".equals(last.getExtraType()) || "NO_BALL".equals(last.getExtraType())) {
                sStats.setRuns(Math.max(0, sStats.getRuns() - last.getRunsScored()));
                if (last.getRunsScored() == 4) sStats.setFours(Math.max(0, sStats.getFours() - 1));
                if (last.getRunsScored() == 6) sStats.setSixes(Math.max(0, sStats.getSixes() - 1));
            }
            if (last.isLegalDelivery()) {
                sStats.setBallsFaced(Math.max(0, sStats.getBallsFaced() - 1));
            }
            statsRepository.save(sStats);
        }

        if (last.getBowler() != null) {
            PlayerInningsStats bStats = getOrCreateStats(innings, last.getBowler(), null);
            if (last.isLegalDelivery()) {
                bStats.setBallsBowled(Math.max(0, bStats.getBallsBowled() - 1));
            }
            if (!"BYE".equals(last.getExtraType()) && !"LEG_BYE".equals(last.getExtraType())) {
                bStats.setRunsConceded(Math.max(0, bStats.getRunsConceded() - totalToRevert));
            }
            if (last.isMaidenAwarded()) {
                bStats.setMaidens(Math.max(0, bStats.getMaidens() - 1));
            }
            if (last.isWicket() && last.getWicketType() != null && BOWLER_WICKET_TYPES.contains(last.getWicketType())) {
                bStats.setWicketsTaken(Math.max(0, bStats.getWicketsTaken() - 1));
            }
            statsRepository.save(bStats);
        }

        if (last.isWicket()) {
            innings.setTotalWickets(Math.max(0, innings.getTotalWickets() - 1));
            if (last.getDismissedPlayer() != null) {
                PlayerInningsStats dStats = getOrCreateStats(innings, last.getDismissedPlayer(), null);
                dStats.setOut(false);
                dStats.setDismissalText("Not out");
                statsRepository.save(dStats);
            }
        }

        innings.setStriker(last.getStriker());
        innings.setNonStriker(last.getNonStriker());
        innings.setCurrentBowler(last.getBowler());
        innings.setStatus("IN_PROGRESS");

        deliveryRepository.delete(last);
        Innings saved = inningsRepository.save(innings);
        rankingService.evictCache();

        LiveScoreDto dto = buildLiveScore(innings.getMatch(), saved);
        broadcastScore(innings.getMatch().getId(), dto);
        return dto;
    }

    @Transactional
    public LiveScoreDto completeInnings(Long inningsId) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));
        innings.setStatus("COMPLETED");
        Innings saved = inningsRepository.save(innings);

        notificationService.notifyInningsCompleted(
            saved.getMatch(),
            saved.getId(),
            saved.getInningsNumber(),
            saved.getBattingTeam().getName(),
            saved.getTotalRuns(),
            saved.getTotalWickets(),
            saved.getOversCompletedFormatted()
        );

        LiveScoreDto dto = buildLiveScore(innings.getMatch(), saved);
        broadcastScore(innings.getMatch().getId(), dto);
        return dto;
    }

    @Transactional
    public LiveScoreDto completeMatch(Long matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        inningsList.forEach(i -> {
            if (!"COMPLETED".equalsIgnoreCase(i.getStatus())) {
                i.setStatus("COMPLETED");
                inningsRepository.save(i);
            }
        });

        String resultSummary = computeMatchResult(inningsList);
        String winnerName = computeWinningTeamName(inningsList);
        String potm = computePlayerOfTheMatch(inningsList);
        match.setStatus("COMPLETED");
        match.setResultSummary(resultSummary);
        match.setWinningTeamName(winnerName);
        match.setPlayerOfTheMatch(potm);
        matchRepository.save(match);

        rankingService.refreshAndRecordSnapshots(match.getFormat());
        rankingService.refreshAndRecordSnapshots("OVERALL");
        if (match.getTournament() != null) {
            tournamentStandingsService.recordStandingsSnapshotAndBroadcast(match.getTournament().getId());
        }
        notificationService.notifyMatchCompleted(match);

        Innings active = inningsList.isEmpty() ? null : inningsList.get(inningsList.size() - 1);
        LiveScoreDto dto = buildLiveScore(match, active);
        broadcastScore(matchId, dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public LiveScoreDto getLiveScore(Long matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));
        List<Innings> list = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        Innings active = list.stream()
            .filter(i -> "IN_PROGRESS".equalsIgnoreCase(i.getStatus()))
            .findFirst()
            .orElse(list.isEmpty() ? null : list.get(list.size() - 1));
        return buildLiveScore(match, active);
    }

    @Transactional(readOnly = true)
    public ScorecardDto getScorecard(Long inningsId) {
        Innings innings = inningsRepository.findById(inningsId)
            .orElseThrow(() -> new ResourceNotFoundException("Innings not found with id: " + inningsId));

        List<PlayerInningsStats> allStats = statsRepository.findByInningsIdOrderByBattingOrderAscIdAsc(inningsId);
        List<ScorecardDto.BatterRowDto> batting = new ArrayList<>();
        List<ScorecardDto.BowlerRowDto> bowling = new ArrayList<>();

        for (PlayerInningsStats st : allStats) {
            if (st.getBattingOrder() != null || st.getBallsFaced() > 0 || st.isOut()) {
                batting.add(new ScorecardDto.BatterRowDto(
                    st.getPlayer().getId(),
                    st.getPlayer().getFullName(),
                    st.getRuns(),
                    st.getBallsFaced(),
                    st.getFours(),
                    st.getSixes(),
                    st.getStrikeRate(),
                    st.isOut(),
                    st.getDismissalText() != null ? st.getDismissalText() : "Not out"
                ));
            }
            if (st.getBallsBowled() > 0) {
                bowling.add(new ScorecardDto.BowlerRowDto(
                    st.getPlayer().getId(),
                    st.getPlayer().getFullName(),
                    st.getOversBowledFormatted(),
                    st.getMaidens(),
                    st.getRunsConceded(),
                    st.getWicketsTaken(),
                    st.getEconomy()
                ));
            }
        }

        List<BallDelivery> deliveries = deliveryRepository.findByInningsIdOrderBySequenceNumberDesc(inningsId);
        List<BallDelivery> chronological = new ArrayList<>(deliveries);
        Collections.reverse(chronological);

        List<ScorecardDto.FallOfWicketDto> fow = new ArrayList<>();
        int runningRuns = 0;
        int runningWickets = 0;
        for (BallDelivery d : chronological) {
            runningRuns += d.getRunsScored() + d.getExtraRuns();
            if (d.isWicket()) {
                runningWickets += 1;
                fow.add(new ScorecardDto.FallOfWicketDto(
                    runningWickets,
                    runningRuns + "/" + runningWickets,
                    d.getOverNumber() + "." + d.getBallNumber(),
                    d.getDismissedPlayer() != null ? d.getDismissedPlayer().getFullName() : "Batter"
                ));
            }
        }

        return new ScorecardDto(
            innings.getId(),
            innings.getMatch().getId(),
            innings.getInningsNumber(),
            innings.getBattingTeam().getName(),
            innings.getBowlingTeam().getName(),
            innings.getTotalRuns(),
            innings.getTotalWickets(),
            innings.getOversCompletedFormatted(),
            innings.getWides(),
            innings.getNoBalls(),
            innings.getByes(),
            innings.getLegByes(),
            innings.getTotalExtras(),
            innings.getStatus(),
            batting,
            bowling,
            fow
        );
    }

    @Transactional(readOnly = true)
    public List<BallDeliveryDto> getDeliveries(Long inningsId) {
        if (!inningsRepository.existsById(inningsId)) {
            throw new ResourceNotFoundException("Innings not found with id: " + inningsId);
        }
        return deliveryRepository.findByInningsIdOrderBySequenceNumberDesc(inningsId)
            .stream()
            .map(this::toDeliveryDto)
            .toList();
    }

    private void broadcastScore(Long matchId, LiveScoreDto dto) {
        String destination = "/topic/matches/" + matchId + "/live-score";
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    messagingTemplate.convertAndSend(destination, dto);
                }
            });
        } else {
            messagingTemplate.convertAndSend(destination, dto);
        }
    }

    private LiveScoreDto buildLiveScore(Match match, Innings innings) {
        if (innings == null) {
            return new LiveScoreDto(
                match.getId(),
                match.getMatchTitle(),
                match.getFormat(),
                match.getStatus(),
                match.getResultSummary(),
                null, 0, "NOT_STARTED",
                match.getTeam1().getName(),
                match.getTeam2().getName(),
                0, 0, "0.0", match.getOvers(), 0, 0.0,
                null, null, 0, 0, 0, 0, 0,
                null, null, 0, 0, null, null, 0, 0, null, null, 0, 0, "0.0",
                0, List.of(), List.of(), false
            );
        }

        int balls = innings.getTotalLegalBalls();
        double crr = balls > 0 ? Math.round(((innings.getTotalRuns() * 6.0) / balls) * 100.0) / 100.0 : 0.0;

        Double rrr = null;
        if (innings.getTargetRuns() != null) {
            int remRuns = Math.max(0, innings.getTargetRuns() - innings.getTotalRuns());
            int remBalls = Math.max(0, innings.getOversLimit() * 6 - balls);
            rrr = remBalls > 0 ? Math.round(((remRuns * 6.0) / remBalls) * 100.0) / 100.0 : 0.0;
        }

        PlayerInningsStats sStats = innings.getStriker() != null
            ? statsRepository.findByInningsIdAndPlayerId(innings.getId(), innings.getStriker().getId()).orElse(null)
            : null;
        PlayerInningsStats nsStats = innings.getNonStriker() != null
            ? statsRepository.findByInningsIdAndPlayerId(innings.getId(), innings.getNonStriker().getId()).orElse(null)
            : null;
        PlayerInningsStats bStats = innings.getCurrentBowler() != null
            ? statsRepository.findByInningsIdAndPlayerId(innings.getId(), innings.getCurrentBowler().getId()).orElse(null)
            : null;

        List<BallDelivery> deliveries = deliveryRepository.findByInningsIdOrderBySequenceNumberDesc(innings.getId());
        List<BallDeliveryDto> recentCommentary = deliveries.stream().limit(15).map(this::toDeliveryDto).toList();
        List<String> recentBalls = deliveries.stream().limit(12).map(this::formatBallBadge).collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        Collections.reverse(recentBalls);

        int lastSeq = deliveries.isEmpty() ? 0 : deliveries.get(0).getSequenceNumber();
        boolean freeHit = isNextBallFreeHit(deliveries);

        return new LiveScoreDto(
            match.getId(),
            match.getMatchTitle(),
            match.getFormat(),
            match.getStatus(),
            match.getResultSummary(),
            innings.getId(),
            innings.getInningsNumber(),
            innings.getStatus(),
            innings.getBattingTeam().getName(),
            innings.getBowlingTeam().getName(),
            innings.getTotalRuns(),
            innings.getTotalWickets(),
            innings.getOversCompletedFormatted(),
            innings.getOversLimit(),
            balls,
            crr,
            innings.getTargetRuns(),
            rrr,
            innings.getWides(),
            innings.getNoBalls(),
            innings.getByes(),
            innings.getLegByes(),
            innings.getTotalExtras(),
            innings.getStriker() != null ? innings.getStriker().getId() : null,
            innings.getStriker() != null ? innings.getStriker().getFullName() : null,
            sStats != null ? sStats.getRuns() : 0,
            sStats != null ? sStats.getBallsFaced() : 0,
            innings.getNonStriker() != null ? innings.getNonStriker().getId() : null,
            innings.getNonStriker() != null ? innings.getNonStriker().getFullName() : null,
            nsStats != null ? nsStats.getRuns() : 0,
            nsStats != null ? nsStats.getBallsFaced() : 0,
            innings.getCurrentBowler() != null ? innings.getCurrentBowler().getId() : null,
            innings.getCurrentBowler() != null ? innings.getCurrentBowler().getFullName() : null,
            bStats != null ? bStats.getWicketsTaken() : 0,
            bStats != null ? bStats.getRunsConceded() : 0,
            bStats != null ? bStats.getOversBowledFormatted() : "0.0",
            lastSeq,
            recentBalls,
            recentCommentary,
            freeHit
        );
    }

    private boolean isNextBallFreeHit(List<BallDelivery> descendingDeliveries) {
        if (descendingDeliveries == null || descendingDeliveries.isEmpty()) {
            return false;
        }
        for (BallDelivery d : descendingDeliveries) {
            String ext = d.getExtraType();
            if ("NO_BALL".equalsIgnoreCase(ext)) {
                return true;
            }
            if ("WIDE".equalsIgnoreCase(ext)) {
                continue;
            }
            return false;
        }
        return false;
    }

    private String computeMatchResult(List<Innings> list) {
        if (list.size() < 2) {
            return list.isEmpty() ? "Match Completed" : list.get(0).getBattingTeam().getName() + " scored " + list.get(0).getTotalRuns();
        }
        Innings first = list.get(0);
        Innings second = list.get(1);
        if (second.getTotalRuns() > first.getTotalRuns()) {
            int wicketsLeft = Math.max(1, 10 - second.getTotalWickets());
            return second.getBattingTeam().getName() + " won by " + wicketsLeft + " wickets";
        }
        if (first.getTotalRuns() > second.getTotalRuns()) {
            int margin = first.getTotalRuns() - second.getTotalRuns();
            return first.getBattingTeam().getName() + " won by " + margin + " runs";
        }
        return "Match Tied";
    }

    private String computeWinningTeamName(List<Innings> list) {
        if (list.size() < 2) return null;
        Innings first = list.get(0);
        Innings second = list.get(1);
        if (second.getTotalRuns() > first.getTotalRuns()) {
            return second.getBattingTeam().getName();
        }
        if (first.getTotalRuns() > second.getTotalRuns()) {
            return first.getBattingTeam().getName();
        }
        return null;
    }

    private String computePlayerOfTheMatch(List<Innings> list) {
        String bestPlayer = null;
        int bestScore = -1;
        for (Innings inn : list) {
            for (PlayerInningsStats st : statsRepository.findByInningsIdOrderByBattingOrderAscIdAsc(inn.getId())) {
                int impact = st.getRuns() + (st.getWicketsTaken() * 25);
                if (impact > bestScore) {
                    bestScore = impact;
                    bestPlayer = st.getPlayer().getFullName();
                }
            }
        }
        return bestPlayer;
    }

    private BallDeliveryDto toDeliveryDto(BallDelivery d) {
        return new BallDeliveryDto(
            d.getId(),
            d.getSequenceNumber(),
            d.getOverNumber(),
            d.getBallNumber(),
            d.getOverNumber() + "." + d.getBallNumber(),
            d.getStriker() != null ? d.getStriker().getFullName() : null,
            d.getBowler() != null ? d.getBowler().getFullName() : null,
            d.getRunsScored(),
            d.getExtraType(),
            d.getExtraRuns(),
            d.isWicket(),
            d.getWicketType(),
            d.getDismissedPlayer() != null ? d.getDismissedPlayer().getFullName() : null,
            d.isLegalDelivery(),
            formatBallBadge(d),
            d.getCommentary(),
            d.getDeliveredAt()
        );
    }

    private String formatBallBadge(BallDelivery d) {
        if (d.isWicket()) return "W";
        return switch (d.getExtraType()) {
            case "WIDE" -> "WD";
            case "NO_BALL" -> "NB";
            case "BYE" -> d.getExtraRuns() + "B";
            case "LEG_BYE" -> d.getExtraRuns() + "LB";
            default -> String.valueOf(d.getRunsScored());
        };
    }

    private String formatDismissal(String wicketType, Player bowler) {
        String bowlerName = bowler != null ? bowler.getFullName() : "Bowler";
        return switch (wicketType) {
            case "BOWLED" -> "b " + bowlerName;
            case "CAUGHT" -> "c Fielder b " + bowlerName;
            case "LBW" -> "lbw b " + bowlerName;
            case "STUMPED" -> "st Keeper b " + bowlerName;
            case "HIT_WICKET" -> "hit wicket b " + bowlerName;
            case "RUN_OUT" -> "run out";
            default -> "out";
        };
    }

    private String buildCommentary(
        Player bowler, Player striker, int runs, String extraType, int extraRuns,
        boolean wicket, String wicketType, Player dismissed
    ) {
        String bName = bowler != null ? bowler.getFullName() : "Bowler";
        String sName = striker != null ? striker.getFullName() : "Batter";
        if (wicket) {
            String outName = dismissed != null ? dismissed.getFullName() : sName;
            return "WICKET (" + wicketType + ")! " + outName + " is out off " + bName + ".";
        }
        return switch (extraType) {
            case "WIDE" -> bName + " to " + sName + ": Wide ball (" + extraRuns + " extra).";
            case "NO_BALL" -> bName + " to " + sName + ": No ball! " + (1 + runs) + " run(s) added.";
            case "BYE" -> bName + " to " + sName + ": " + extraRuns + " Bye(s).";
            case "LEG_BYE" -> bName + " to " + sName + ": " + extraRuns + " Leg Bye(s).";
            default -> bName + " to " + sName + ": " + (runs == 4 ? "FOUR!" : runs == 6 ? "SIX!" : runs + " run(s).");
        };
    }

    private void swapStrike(Innings innings) {
        Player temp = innings.getStriker();
        innings.setStriker(innings.getNonStriker());
        innings.setNonStriker(temp);
    }

    private Player findPlayer(Long id) {
        return playerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + id));
    }

    private void assertPlayerInTeam(Player player, Team team, String label) {
        if (team == null) return;
        boolean inTeam = (player.getCurrentTeam() != null && player.getCurrentTeam().getId().equals(team.getId()))
            || team.getPlayers().stream().anyMatch(p -> p.getId().equals(player.getId()));
        if (!inTeam) {
            throw new IllegalArgumentException(label + " must belong to the fielding team (" + team.getName() + ")");
        }
    }

    private void assertPlayerEligibleForTeam(Player player, Team team, String label) {
        if (team == null) return;
        boolean teamHasRoster = !team.getSquadPlayers().isEmpty() || !team.getPlayers().isEmpty();
        if (player.getCurrentTeam() == null && !teamHasRoster) {
            return; // Allow unrostered test fixtures when team has no squad configured
        }
        boolean inTeam = (player.getCurrentTeam() != null && player.getCurrentTeam().getId().equals(team.getId()))
            || team.getPlayers().stream().anyMatch(p -> p.getId().equals(player.getId()));
        if (!inTeam) {
            throw new IllegalArgumentException(label + " must belong to " + team.getName());
        }
    }

    private void assertBowlerInPlayingXiIfConfigured(Match match, Team bowlingTeam, Player bowler) {
        if (match == null || bowlingTeam == null || bowler == null) return;
        List<MatchPlayingXi> xi = playingXiRepository.findByMatchIdAndTeamIdOrderByBattingOrderAsc(
            match.getId(), bowlingTeam.getId()
        );
        if (xi.isEmpty()) return;
        boolean inXi = xi.stream()
            .filter(e -> !e.isSubstitute())
            .anyMatch(e -> e.getPlayer().getId().equals(bowler.getId()));
        if (!inXi) {
            throw new IllegalArgumentException(bowler.getFullName() + " is not in the Playing XI for " + bowlingTeam.getName());
        }
    }

    private Integer resolveMaxBowlerOvers(String format, Integer oversLimit) {
        if ("TEST".equalsIgnoreCase(format)) {
            return null;
        }
        if ("T10".equalsIgnoreCase(format)) return 2;
        if ("T20".equalsIgnoreCase(format)) return 4;
        if ("ODI".equalsIgnoreCase(format)) return 10;
        if (oversLimit != null && oversLimit > 0) {
            return Math.max(1, (int) Math.ceil(oversLimit / 5.0));
        }
        return null;
    }

    private PlayerInningsStats getOrCreateStats(Innings innings, Player player, Integer battingOrder) {
        return statsRepository.findByInningsIdAndPlayerId(innings.getId(), player.getId())
            .orElseGet(() -> {
                PlayerInningsStats st = new PlayerInningsStats();
                st.setInnings(innings);
                st.setPlayer(player);
                st.setBattingOrder(battingOrder);
                st.setDismissalText("Not out");
                return statsRepository.save(st);
            });
    }

    private int resolveDefaultOvers(String format) {
        if ("T10".equalsIgnoreCase(format)) return 10;
        if ("ODI".equalsIgnoreCase(format)) return 50;
        return 20;
    }
}

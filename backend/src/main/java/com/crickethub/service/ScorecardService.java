package com.crickethub.service;

import com.crickethub.dto.MatchScorecardDto;
import com.crickethub.dto.OverSummaryDto;
import com.crickethub.dto.PartnershipDto;
import com.crickethub.dto.ScorecardDto;
import com.crickethub.entity.BallDelivery;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.BallDeliveryRepository;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ScorecardService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallDeliveryRepository deliveryRepository;
    private final LiveScoringService liveScoringService;
    private final PartnershipService partnershipService;

    public ScorecardService(
        MatchRepository matchRepository,
        InningsRepository inningsRepository,
        BallDeliveryRepository deliveryRepository,
        LiveScoringService liveScoringService,
        PartnershipService partnershipService
    ) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.liveScoringService = liveScoringService;
        this.partnershipService = partnershipService;
    }

    public MatchScorecardDto getMatchScorecard(Long matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        List<MatchScorecardDto.InningsDetailScorecardDto> details = new ArrayList<>();

        int ppOvers = resolvePowerplayOvers(match.getFormat());

        for (Innings innings : inningsList) {
            ScorecardDto sc = liveScoringService.getScorecard(innings.getId());
            List<PartnershipDto> partnerships = partnershipService.computePartnerships(innings.getId());
            List<OverSummaryDto> overSummaries = buildOverSummaries(innings.getId());

            int ppRuns = 0;
            int ppWickets = 0;
            for (OverSummaryDto os : overSummaries) {
                if (os.overNumber() <= ppOvers) {
                    ppRuns += os.runsInOver();
                    ppWickets += os.wicketsInOver();
                }
            }

            details.add(new MatchScorecardDto.InningsDetailScorecardDto(
                sc,
                partnerships,
                ppRuns,
                ppWickets,
                overSummaries
            ));
        }

        return new MatchScorecardDto(
            match.getId(),
            match.getMatchTitle(),
            match.getFormat(),
            match.getStatus(),
            match.getResultSummary(),
            details
        );
    }

    public List<OverSummaryDto> buildOverSummaries(Long inningsId) {
        List<BallDelivery> deliveries = deliveryRepository.findByInningsIdOrderBySequenceNumberAsc(inningsId);
        if (deliveries.isEmpty()) return List.of();

        Map<Integer, List<BallDelivery>> byOver = new LinkedHashMap<>();
        for (BallDelivery d : deliveries) {
            byOver.computeIfAbsent(d.getOverNumber() + 1, k -> new ArrayList<>()).add(d);
        }

        List<OverSummaryDto> summaries = new ArrayList<>();
        int cumulativeRuns = 0;
        int cumulativeWickets = 0;

        for (Map.Entry<Integer, List<BallDelivery>> entry : byOver.entrySet()) {
            int overNum = entry.getKey();
            List<BallDelivery> balls = entry.getValue();
            int runsInOver = 0;
            int wicketsInOver = 0;
            String bowlerName = null;
            List<String> badges = new ArrayList<>();

            for (BallDelivery b : balls) {
                if (bowlerName == null && b.getBowler() != null) {
                    bowlerName = b.getBowler().getFullName();
                }
                runsInOver += b.getRunsScored() + b.getExtraRuns();
                if (b.isWicket()) wicketsInOver++;
                badges.add(formatBadge(b));
            }

            cumulativeRuns += runsInOver;
            cumulativeWickets += wicketsInOver;

            summaries.add(new OverSummaryDto(
                overNum,
                bowlerName != null ? bowlerName : "Bowler",
                runsInOver,
                wicketsInOver,
                cumulativeRuns,
                cumulativeWickets,
                badges
            ));
        }

        return summaries;
    }

    public Map<Integer, List<OverSummaryDto>> getMatchOverSummaries(Long matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ResourceNotFoundException("Match not found with id: " + matchId);
        }
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        Map<Integer, List<OverSummaryDto>> result = new LinkedHashMap<>();
        for (Innings innings : inningsList) {
            result.put(innings.getInningsNumber(), buildOverSummaries(innings.getId()));
        }
        return result;
    }

    public Map<Integer, List<PartnershipDto>> getMatchPartnerships(Long matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ResourceNotFoundException("Match not found with id: " + matchId);
        }
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        Map<Integer, List<PartnershipDto>> result = new LinkedHashMap<>();
        for (Innings innings : inningsList) {
            result.put(innings.getInningsNumber(), partnershipService.computePartnerships(innings.getId()));
        }
        return result;
    }

    private int resolvePowerplayOvers(String format) {
        if ("T10".equalsIgnoreCase(format)) return 3;
        if ("ODI".equalsIgnoreCase(format)) return 10;
        return 6;
    }

    private String formatBadge(BallDelivery d) {
        if (d.isWicket()) return "W";
        return switch (d.getExtraType()) {
            case "WIDE" -> "WD";
            case "NO_BALL" -> "NB";
            case "BYE" -> d.getExtraRuns() + "B";
            case "LEG_BYE" -> d.getExtraRuns() + "LB";
            default -> String.valueOf(d.getRunsScored());
        };
    }
}

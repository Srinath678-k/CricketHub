package com.crickethub.service;

import com.crickethub.dto.MatchRequest;
import com.crickethub.dto.MatchStatusRequest;
import com.crickethub.dto.MatchSummaryDto;
import com.crickethub.dto.MyLiveMatchDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class MatchService {

    private static final Map<String, String> ALLOWED_FORMATS = Map.of(
        "T20", "T20",
        "ODI", "ODI",
        "TEST", "Test",
        "T10", "T10",
        "TURF 10", "Turf 10"
    );

    private static final Map<String, Set<String>> VALID_STATUS_TRANSITIONS = Map.of(
        "UPCOMING", Set.of("UPCOMING", "LIVE", "ABANDONED"),
        "LIVE", Set.of("LIVE", "COMPLETED", "ABANDONED"),
        "COMPLETED", Set.of("COMPLETED"),
        "ABANDONED", Set.of("ABANDONED")
    );

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final TournamentRepository tournamentRepository;
    private final InningsRepository inningsRepository;
    private final AccessControlService accessControl;

    public MatchService(
        MatchRepository matchRepository,
        TeamRepository teamRepository,
        TournamentRepository tournamentRepository,
        InningsRepository inningsRepository,
        AccessControlService accessControl
    ) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.tournamentRepository = tournamentRepository;
        this.inningsRepository = inningsRepository;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public List<MyLiveMatchDto> getMyLiveMatches(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return List.of();
        }
        List<Match> liveMatches = matchRepository.findByStatusIgnoreCase("LIVE");
        List<MyLiveMatchDto> result = new ArrayList<>();
        for (Match match : liveMatches) {
            if (!accessControl.canScoreMatch(match, authentication)) {
                continue;
            }
            List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
            Innings active = inningsList.stream()
                .filter(i -> "IN_PROGRESS".equalsIgnoreCase(i.getStatus()))
                .findFirst()
                .orElse(inningsList.isEmpty() ? null : inningsList.get(inningsList.size() - 1));
            result.add(new MyLiveMatchDto(
                match.getId(),
                match.getMatchTitle() != null ? match.getMatchTitle() : match.getTeam1().getName() + " vs " + match.getTeam2().getName(),
                match.getFormat(),
                match.getTeam1().getName(),
                match.getTeam1().getShortCode(),
                match.getTeam2().getName(),
                match.getTeam2().getShortCode(),
                active != null ? active.getBattingTeam().getName() : match.getTeam1().getName(),
                active != null ? active.getTotalRuns() : 0,
                active != null ? active.getTotalWickets() : 0,
                active != null ? active.getOversCompletedFormatted() : "0.0",
                active != null ? active.getOversLimit() : match.getOvers()
            ));
        }
        return result;
    }

    @Transactional
    public MatchSummaryDto setPlayerOfTheMatch(Long id, String playerOfTheMatch, Authentication authentication) {
        Match match = matchRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
        if (authentication != null) {
            accessControl.assertMatchScoringAuthorized(match, authentication);
        }
        if (!"COMPLETED".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalArgumentException("Player of the Match can only be selected after the match is completed");
        }
        if (playerOfTheMatch == null || playerOfTheMatch.isBlank()) {
            throw new IllegalArgumentException("Player of the Match name is required");
        }
        match.setPlayerOfTheMatch(playerOfTheMatch.trim());
        return toDto(matchRepository.save(match));
    }

    @Transactional(readOnly = true)
    public PagedResponse<MatchSummaryDto> getMatches(
        String search,
        String status,
        String format,
        Long tournamentId,
        Long teamId,
        LocalDate matchDate,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<Match> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("venue")), pattern),
                    cb.like(cb.lower(root.get("team1").get("name")), pattern),
                    cb.like(cb.lower(root.get("team2").get("name")), pattern)
                ));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("status")), status.trim().toLowerCase()));
            }
            if (format != null && !format.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("format")), format.trim().toLowerCase()));
            }
            if (tournamentId != null) {
                predicates.add(cb.equal(root.get("tournament").get("id"), tournamentId));
            }
            if (teamId != null) {
                predicates.add(cb.or(
                    cb.equal(root.get("team1").get("id"), teamId),
                    cb.equal(root.get("team2").get("id"), teamId)
                ));
            }
            if (matchDate != null) {
                predicates.add(cb.equal(root.get("matchDate"), matchDate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<MatchSummaryDto> pageData = matchRepository.findAll(spec, pageable).map(this::toDto);
        return PagedResponse.from(pageData);
    }

    @Transactional(readOnly = true)
    public MatchSummaryDto getMatchById(Long id) {
        Match match = matchRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
        return toDto(match);
    }

    @Transactional
    public MatchSummaryDto createMatch(MatchRequest req) {
        return createMatch(req, null);
    }

    @Transactional
    public MatchSummaryDto createMatch(MatchRequest req, Authentication authentication) {
        Match match = new Match();
        applyRequest(match, req);
        User creator = accessControl.resolveOptionalUser(authentication);
        if (creator != null) {
            match.setCreatedBy(creator);
        }
        return toDto(matchRepository.save(match));
    }

    @Transactional
    public MatchSummaryDto updateMatch(Long id, MatchRequest req) {
        return updateMatch(id, req, null);
    }

    @Transactional
    public MatchSummaryDto updateMatch(Long id, MatchRequest req, Authentication authentication) {
        Match match = matchRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
        if (authentication != null) {
            accessControl.assertMatchScoringAuthorized(match, authentication);
        }
        applyRequest(match, req);
        return toDto(matchRepository.save(match));
    }

    @Transactional
    public MatchSummaryDto updateMatchStatus(Long id, MatchStatusRequest req, Authentication authentication) {
        Match match = matchRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
        if (authentication != null) {
            accessControl.assertMatchScoringAuthorized(match, authentication);
        }
        String nextStatus = normalizeAndValidateStatus(match.getStatus(), req.status(), false);
        match.setStatus(nextStatus);
        if ("ABANDONED".equals(nextStatus)) {
            String reason = req.reason() != null && !req.reason().isBlank()
                ? "Match abandoned: " + req.reason().trim()
                : "Match abandoned";
            match.setResultSummary(reason);
        }
        return toDto(matchRepository.save(match));
    }

    @Transactional
    public void deleteMatch(Long id) {
        deleteMatch(id, null);
    }

    @Transactional
    public void deleteMatch(Long id, Authentication authentication) {
        Match match = matchRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + id));
        if (authentication != null) {
            accessControl.assertMatchScoringAuthorized(match, authentication);
        }
        String currentStatus = match.getStatus() != null ? match.getStatus().toUpperCase(Locale.ENGLISH) : "UPCOMING";
        if ("LIVE".equals(currentStatus) || "COMPLETED".equals(currentStatus)) {
            throw new IllegalArgumentException("Live or completed matches cannot be deleted");
        }
        matchRepository.delete(match);
    }

    private void applyRequest(Match match, MatchRequest req) {
        if (req.team1Id().equals(req.team2Id())) {
            throw new IllegalArgumentException("Team 1 and Team 2 cannot be the same team");
        }
        int matchYear = req.matchDate().getYear();
        if (matchYear < 2020 || matchYear > 2100) {
            throw new IllegalArgumentException("Match date year must be 4 digits between 2020 and 2100");
        }

        String formatKey = req.format().trim().toUpperCase(Locale.ENGLISH);
        String canonicalFormat = ALLOWED_FORMATS.get(formatKey);
        if (canonicalFormat == null) {
            throw new IllegalArgumentException("Unsupported match format: " + req.format());
        }

        Team team1 = teamRepository.findById(req.team1Id())
            .orElseThrow(() -> new ResourceNotFoundException("Team 1 not found with id: " + req.team1Id()));
        Team team2 = teamRepository.findById(req.team2Id())
            .orElseThrow(() -> new ResourceNotFoundException("Team 2 not found with id: " + req.team2Id()));

        Tournament tournament = null;
        if (req.tournamentId() != null) {
            tournament = tournamentRepository.findById(req.tournamentId())
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + req.tournamentId()));
        }

        boolean isNew = match.getId() == null;
        String requestedStatus = req.status() != null && !req.status().isBlank()
            ? req.status().trim().toUpperCase(Locale.ENGLISH)
            : (isNew ? "UPCOMING" : match.getStatus());
        String validatedStatus = normalizeAndValidateStatus(match.getStatus(), requestedStatus, isNew);

        String trimmedTime = req.matchTime().trim();
        if (!"ABANDONED".equals(validatedStatus) && matchRepository.existsConflictingFixture(
            match.getId(), team1.getId(), team2.getId(), req.matchDate(), trimmedTime
        )) {
            throw new DuplicateResourceException("matchDate", "One of the selected teams already has a fixture at this date and time");
        }

        match.setMatchTitle(req.matchTitle() != null && !req.matchTitle().isBlank()
            ? req.matchTitle().trim()
            : team1.getName() + " vs " + team2.getName());
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setTournament(tournament);
        match.setMatchDate(req.matchDate());
        match.setMatchTime(trimmedTime);
        match.setVenue(req.venue().trim());
        match.setFormat(canonicalFormat);
        match.setOvers(req.overs() != null ? req.overs() : 20);
        match.setStatus(validatedStatus);
        match.setTossWinner(req.tossWinner());
        match.setTossDecision(req.tossDecision());
        match.setResultSummary(req.resultSummary());
        match.setWinningTeamName(req.winningTeamName());
        match.setDescription(req.description());
    }

    private String normalizeAndValidateStatus(String currentStatus, String requestedStatus, boolean isNew) {
        if (requestedStatus == null || requestedStatus.isBlank()) {
            throw new IllegalArgumentException("Match status is required");
        }
        String next = requestedStatus.trim().toUpperCase(Locale.ENGLISH);
        if (!VALID_STATUS_TRANSITIONS.containsKey(next)) {
            throw new IllegalArgumentException("Invalid match status: " + requestedStatus);
        }
        if (isNew) {
            if ("COMPLETED".equals(next)) {
                throw new IllegalArgumentException("A new match cannot be created directly as COMPLETED");
            }
            return next;
        }
        String current = currentStatus != null ? currentStatus.trim().toUpperCase(Locale.ENGLISH) : "UPCOMING";
        Set<String> allowed = VALID_STATUS_TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(next)) {
            throw new IllegalArgumentException("Invalid status transition from " + current + " to " + next);
        }
        return next;
    }

    public MatchSummaryDto toDto(Match m) {
        return new MatchSummaryDto(
            m.getId(),
            m.getMatchTitle() != null ? m.getMatchTitle() : m.getTeam1().getName() + " vs " + m.getTeam2().getName(),
            m.getTeam1().getId(),
            m.getTeam1().getName(),
            m.getTeam1().getShortCode(),
            m.getTeam1().getCaptain() != null ? m.getTeam1().getCaptain().getId() : null,
            m.getTeam2().getId(),
            m.getTeam2().getName(),
            m.getTeam2().getShortCode(),
            m.getTeam2().getCaptain() != null ? m.getTeam2().getCaptain().getId() : null,
            m.getCreatedBy() != null ? m.getCreatedBy().getId() : null,
            m.getTournament() != null ? m.getTournament().getId() : null,
            m.getTournament() != null ? m.getTournament().getName() : null,
            m.getFormat(),
            m.getOvers(),
            m.getMatchDate(),
            m.getMatchTime(),
            m.getVenue(),
            m.getStatus(),
            m.getTossWinner(),
            m.getTossDecision(),
            m.getResultSummary(),
            m.getWinningTeamName(),
            m.getPlayerOfTheMatch(),
            m.getDescription()
        );
    }
}

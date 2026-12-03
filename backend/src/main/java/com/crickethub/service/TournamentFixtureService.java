package com.crickethub.service;

import com.crickethub.dto.CreateFixtureRequest;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.UpdateFixtureRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TournamentFixtureService {

    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;
    private final AccessControlService accessControl;

    public TournamentFixtureService(
        TournamentRepository tournamentRepository,
        TeamRepository teamRepository,
        MatchRepository matchRepository,
        AccessControlService accessControl
    ) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.matchRepository = matchRepository;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public List<TournamentFixtureDto> getTournamentFixtures(
        Long tournamentId,
        String status,
        Long teamId,
        String stage
    ) {
        if (!tournamentRepository.existsById(tournamentId)) {
            throw new ResourceNotFoundException("Tournament not found with id: " + tournamentId);
        }
        return matchRepository.findByTournamentIdOrderByMatchDateAscMatchTimeAsc(tournamentId)
            .stream()
            .filter(m -> status == null || status.isBlank() || status.equalsIgnoreCase(m.getStatus()))
            .filter(m -> teamId == null || m.getTeam1().getId().equals(teamId) || m.getTeam2().getId().equals(teamId))
            .filter(m -> stage == null || stage.isBlank() || stage.equalsIgnoreCase(m.getStage()))
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public TournamentFixtureDto createFixture(Long tournamentId, CreateFixtureRequest req) {
        return createFixture(tournamentId, req, null);
    }

    @Transactional
    public TournamentFixtureDto createFixture(Long tournamentId, CreateFixtureRequest req, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }

        if (req.team1Id().equals(req.team2Id())) {
            throw new IllegalArgumentException("Team 1 and Team 2 must be different");
        }

        if (matchRepository.existsDuplicateFixture(
            tournamentId, req.team1Id(), req.team2Id(), req.matchDate(), req.matchTime().trim()
        )) {
            throw new IllegalArgumentException("Duplicate fixture already exists for these teams at the scheduled date and time");
        }

        Team team1 = teamRepository.findById(req.team1Id())
            .orElseThrow(() -> new ResourceNotFoundException("Team 1 not found"));
        Team team2 = teamRepository.findById(req.team2Id())
            .orElseThrow(() -> new ResourceNotFoundException("Team 2 not found"));

        Match match = new Match();
        match.setTournament(tournament);
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setMatchTitle(
            req.matchTitle() != null && !req.matchTitle().isBlank()
                ? req.matchTitle().trim()
                : team1.getName() + " vs " + team2.getName()
        );
        match.setFormat(
            req.format() != null && !req.format().isBlank()
                ? req.format().trim()
                : tournament.getFormat()
        );
        match.setOvers(req.overs() != null ? req.overs() : ("ODI".equalsIgnoreCase(match.getFormat()) ? 50 : 20));
        match.setMatchDate(req.matchDate());
        match.setMatchTime(req.matchTime().trim());
        match.setVenue(req.venue().trim());
        match.setStatus("UPCOMING");
        match.setStage(req.stage() != null && !req.stage().isBlank() ? req.stage().trim().toUpperCase() : "LEAGUE");
        match.setFixtureNumber(req.fixtureNumber());

        return toDto(matchRepository.save(match));
    }

    @Transactional
    public TournamentFixtureDto updateFixture(Long fixtureId, UpdateFixtureRequest req) {
        return updateFixture(fixtureId, req, null);
    }

    @Transactional
    public TournamentFixtureDto updateFixture(Long fixtureId, UpdateFixtureRequest req, Authentication authentication) {
        Match match = matchRepository.findById(fixtureId)
            .orElseThrow(() -> new ResourceNotFoundException("Fixture not found with id: " + fixtureId));
        if (authentication != null) {
            if (match.getTournament() != null) {
                accessControl.assertTournamentOrganizerOrAdmin(match.getTournament(), authentication);
            } else {
                accessControl.assertMatchScoringAuthorized(match, authentication);
            }
        }

        if (req.matchDate() != null) match.setMatchDate(req.matchDate());
        if (req.matchTime() != null && !req.matchTime().isBlank()) match.setMatchTime(req.matchTime().trim());
        if (req.venue() != null && !req.venue().isBlank()) match.setVenue(req.venue().trim());
        if (req.stage() != null && !req.stage().isBlank()) match.setStage(req.stage().trim().toUpperCase());
        if (req.fixtureNumber() != null) match.setFixtureNumber(req.fixtureNumber());
        if (req.cancellationReason() != null) match.setCancellationReason(req.cancellationReason().trim());
        if (req.resultSummary() != null) match.setResultSummary(req.resultSummary().trim());
        if (req.status() != null && !req.status().isBlank()) {
            String normalizedStatus = req.status().trim().toUpperCase();
            match.setStatus(normalizedStatus);
            if ("CANCELLED".equals(normalizedStatus) && match.getResultSummary() == null) {
                match.setResultSummary(
                    match.getCancellationReason() != null && !match.getCancellationReason().isBlank()
                        ? "Cancelled: " + match.getCancellationReason()
                        : "Match Cancelled"
                );
            }
        }

        return toDto(matchRepository.save(match));
    }

    @Transactional
    public void deleteFixture(Long fixtureId) {
        deleteFixture(fixtureId, null);
    }

    @Transactional
    public void deleteFixture(Long fixtureId, Authentication authentication) {
        Match match = matchRepository.findById(fixtureId)
            .orElseThrow(() -> new ResourceNotFoundException("Fixture not found with id: " + fixtureId));
        if (authentication != null) {
            if (match.getTournament() != null) {
                accessControl.assertTournamentOrganizerOrAdmin(match.getTournament(), authentication);
            } else {
                accessControl.assertMatchScoringAuthorized(match, authentication);
            }
        }
        matchRepository.delete(match);
    }

    @Transactional(readOnly = true)
    public List<TournamentFixtureDto> getGlobalFixturesByStatus(String status) {
        return matchRepository.findByStatusIgnoreCaseOrderByMatchDateAscMatchTimeAsc(status)
            .stream()
            .map(this::toDto)
            .toList();
    }

    public TournamentFixtureDto toDto(Match m) {
        return new TournamentFixtureDto(
            m.getId(),
            m.getTournament() != null ? m.getTournament().getId() : null,
            m.getTournament() != null ? m.getTournament().getName() : null,
            m.getMatchTitle() != null ? m.getMatchTitle() : m.getTeam1().getShortName() + " vs " + m.getTeam2().getShortName(),
            m.getTeam1().getId(),
            m.getTeam1().getName(),
            m.getTeam1().getShortName(),
            m.getTeam2().getId(),
            m.getTeam2().getName(),
            m.getTeam2().getShortName(),
            m.getFormat(),
            m.getOvers(),
            m.getMatchDate(),
            m.getMatchTime(),
            m.getVenue(),
            m.getStatus(),
            m.getStage() != null ? m.getStage() : "LEAGUE",
            m.getFixtureNumber(),
            m.getResultSummary(),
            m.getWinningTeamName(),
            m.getCancellationReason()
        );
    }
}

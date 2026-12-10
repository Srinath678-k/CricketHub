package com.crickethub.service;

import com.crickethub.dto.CreateFixtureRequest;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.TournamentManagementDtos.DraftFixtureDto;
import com.crickethub.dto.TournamentManagementDtos.FixturePreviewDto;
import com.crickethub.dto.TournamentManagementDtos.GenerateFixturesRequest;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    @Transactional(readOnly = true)
    public FixturePreviewDto previewGeneratedFixtures(Long tournamentId, GenerateFixturesRequest req) {
        return previewGeneratedFixtures(tournamentId, req, null);
    }

    @Transactional(readOnly = true)
    public FixturePreviewDto previewGeneratedFixtures(
        Long tournamentId,
        GenerateFixturesRequest req,
        Authentication authentication
    ) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        return buildDraftPlan(tournament, req);
    }

    @Transactional
    public List<TournamentFixtureDto> generateAndPublishFixtures(
        Long tournamentId,
        GenerateFixturesRequest req,
        Authentication authentication
    ) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }

        FixturePreviewDto preview = buildDraftPlan(tournament, req);
        Map<Long, Team> teamMap = new HashMap<>();
        tournament.getTeams().forEach(t -> teamMap.put(t.getId(), t));

        int overs = req.overs() != null ? req.overs() : ("ODI".equalsIgnoreCase(tournament.getFormat()) ? 50 : 20);
        List<Match> toSave = new ArrayList<>();

        for (DraftFixtureDto draft : preview.fixtures()) {
            if (draft.bye() || draft.team1Id() == null || draft.team2Id() == null) {
                continue;
            }
            if (matchRepository.existsDuplicateFixture(
                tournamentId, draft.team1Id(), draft.team2Id(), draft.matchDate(), draft.matchTime()
            )) {
                throw new IllegalArgumentException(
                    "Duplicate fixture already exists for " + draft.team1Name() + " vs " + draft.team2Name()
                        + " on " + draft.matchDate()
                );
            }
            Team t1 = teamMap.get(draft.team1Id());
            Team t2 = teamMap.get(draft.team2Id());
            Match m = new Match();
            m.setTournament(tournament);
            m.setTeam1(t1);
            m.setTeam2(t2);
            m.setMatchTitle(t1.getName() + " vs " + t2.getName());
            m.setFormat(tournament.getFormat());
            m.setOvers(overs);
            m.setMatchDate(draft.matchDate());
            m.setMatchTime(draft.matchTime());
            m.setVenue(draft.venue());
            m.setStatus("UPCOMING");
            m.setStage(draft.stage());
            m.setFixtureNumber(draft.fixtureNumber());
            toSave.add(m);
        }

        return matchRepository.saveAll(toSave).stream().map(this::toDto).toList();
    }

    private FixturePreviewDto buildDraftPlan(Tournament tournament, GenerateFixturesRequest req) {
        List<Team> approvedTeams = tournament.getTeams().stream()
            .filter(Team::isActive)
            .sorted(Comparator.comparing(Team::getName, String.CASE_INSENSITIVE_ORDER))
            .toList();

        if (approvedTeams.size() < 2) {
            throw new IllegalArgumentException("At least 2 approved active teams are required to generate fixtures");
        }

        String mode = req.mode().trim().toUpperCase();
        LocalDate baseDate = req.startDate() != null ? req.startDate() : tournament.getStartDate();
        if (baseDate.isBefore(tournament.getStartDate()) || baseDate.isAfter(tournament.getEndDate())) {
            throw new IllegalArgumentException("Schedule start date must fall within tournament dates");
        }
        String matchTime = req.matchTime() != null && !req.matchTime().isBlank() ? req.matchTime().trim() : "19:30";
        String venue = req.venue() != null && !req.venue().isBlank() ? req.venue().trim() : tournament.getLocation();
        int stepDays = req.daysBetweenRounds() != null && req.daysBetweenRounds() >= 0 ? req.daysBetweenRounds() : 1;

        List<DraftFixtureDto> drafts = new ArrayList<>();
        List<String> byeTeams = new ArrayList<>();
        int fixtureNo = 1;

        if ("SINGLE_ROUND_ROBIN".equals(mode) || "DOUBLE_ROUND_ROBIN".equals(mode)) {
            List<Team> pool = new ArrayList<>(approvedTeams);
            if (pool.size() % 2 != 0) {
                pool.add(null); // BYE slot for odd team count
            }
            int n = pool.size();
            int roundsCount = n - 1;
            int legs = "DOUBLE_ROUND_ROBIN".equals(mode) ? 2 : 1;

            for (int leg = 0; leg < legs; leg++) {
                List<Team> rotation = new ArrayList<>(pool);
                for (int round = 0; round < roundsCount; round++) {
                    int globalRound = leg * roundsCount + round + 1;
                    LocalDate roundDate = baseDate.plusDays((long) (globalRound - 1) * stepDays);
                    for (int i = 0; i < n / 2; i++) {
                        Team a = rotation.get(i);
                        Team b = rotation.get(n - 1 - i);
                        Team home = (leg % 2 == 0) ? a : b;
                        Team away = (leg % 2 == 0) ? b : a;
                        if (home == null || away == null) {
                            Team byeTeam = home != null ? home : away;
                            if (byeTeam != null) {
                                byeTeams.add(byeTeam.getName() + " (Round " + globalRound + ")");
                                drafts.add(new DraftFixtureDto(
                                    fixtureNo++, globalRound, "LEAGUE",
                                    byeTeam.getId(), byeTeam.getName(), null, "BYE",
                                    true, roundDate, matchTime, venue
                                ));
                            }
                        } else {
                            drafts.add(new DraftFixtureDto(
                                fixtureNo++, globalRound, "LEAGUE",
                                home.getId(), home.getName(), away.getId(), away.getName(),
                                false, roundDate, matchTime, venue
                            ));
                        }
                    }
                    // Rotate all except index 0
                    Team last = rotation.remove(n - 1);
                    rotation.add(1, last);
                }
            }
        } else if ("KNOCKOUT".equals(mode) || "QUARTER_FINAL".equals(mode) || "SEMI_FINAL".equals(mode) || "FINAL".equals(mode)) {
            int count = approvedTeams.size();
            String stage = switch (mode) {
                case "FINAL" -> "FINAL";
                case "SEMI_FINAL" -> "SEMI_FINAL";
                case "QUARTER_FINAL" -> "QUARTER_FINAL";
                default -> count <= 2 ? "FINAL" : (count <= 4 ? "SEMI_FINAL" : "QUARTER_FINAL");
            };
            int bracketSize = 2;
            while (bracketSize < count) bracketSize *= 2;
            if ("FINAL".equals(stage) && count > 2) {
                throw new IllegalArgumentException("FINAL mode requires exactly 2 approved teams");
            }

            List<Team> seeded = new ArrayList<>(approvedTeams);
            while (seeded.size() < bracketSize) {
                seeded.add(null);
            }
            for (int i = 0; i < bracketSize / 2; i++) {
                Team t1 = seeded.get(i);
                Team t2 = seeded.get(bracketSize - 1 - i);
                if (t1 == null && t2 == null) continue;
                if (t1 == null || t2 == null) {
                    Team byeTeam = t1 != null ? t1 : t2;
                    byeTeams.add(byeTeam.getName() + " (" + stage + " BYE)");
                    drafts.add(new DraftFixtureDto(
                        fixtureNo++, 1, stage,
                        byeTeam.getId(), byeTeam.getName(), null, "BYE",
                        true, baseDate, matchTime, venue
                    ));
                } else {
                    drafts.add(new DraftFixtureDto(
                        fixtureNo++, 1, stage,
                        t1.getId(), t1.getName(), t2.getId(), t2.getName(),
                        false, baseDate, matchTime, venue
                    ));
                }
            }
        } else {
            throw new IllegalArgumentException("Unsupported fixture generation mode: " + req.mode());
        }

        return new FixturePreviewDto(tournament.getId(), mode, approvedTeams.size(), byeTeams, drafts);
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
        String currentStatus = match.getStatus() != null ? match.getStatus().toUpperCase(Locale.ENGLISH) : "UPCOMING";
        if ("LIVE".equals(currentStatus) || "COMPLETED".equals(currentStatus)) {
            throw new IllegalArgumentException("Live or completed fixtures cannot be deleted");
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

package com.crickethub.service;

import com.crickethub.dto.KnockoutBracketDto;
import com.crickethub.dto.PointsTableDto;
import com.crickethub.dto.TournamentFixtureDto;
import com.crickethub.dto.TournamentManagementDtos.AdvanceKnockoutRequest;
import com.crickethub.dto.TournamentOverviewDto;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.TournamentStandingSnapshot;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.TournamentStandingSnapshotRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class TournamentStandingsService {

    private static final Set<String> KNOCKOUT_STAGES = Set.of("QUARTER_FINAL", "SEMI_FINAL", "FINAL");

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final InningsRepository inningsRepository;
    private final TournamentStandingSnapshotRepository snapshotRepository;
    private final TournamentFixtureService fixtureService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AccessControlService accessControl;

    public TournamentStandingsService(
        TournamentRepository tournamentRepository,
        MatchRepository matchRepository,
        TeamRepository teamRepository,
        InningsRepository inningsRepository,
        TournamentStandingSnapshotRepository snapshotRepository,
        TournamentFixtureService fixtureService,
        SimpMessagingTemplate messagingTemplate,
        AccessControlService accessControl
    ) {
        this.tournamentRepository = tournamentRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.inningsRepository = inningsRepository;
        this.snapshotRepository = snapshotRepository;
        this.fixtureService = fixtureService;
        this.messagingTemplate = messagingTemplate;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public PointsTableDto getPointsTable(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));

        List<Match> allMatches = matchRepository.findByTournamentIdOrderByMatchDateAscMatchTimeAsc(tournamentId);
        List<Match> leagueMatches = allMatches.stream()
            .filter(m -> m.getStage() == null || !KNOCKOUT_STAGES.contains(m.getStage().toUpperCase(Locale.ENGLISH)))
            .toList();

        Map<Long, TeamAccumulator> table = new LinkedHashMap<>();
        for (Team t : tournament.getTeams()) {
            table.put(t.getId(), new TeamAccumulator(t));
        }
        for (Match m : leagueMatches) {
            table.putIfAbsent(m.getTeam1().getId(), new TeamAccumulator(m.getTeam1()));
            table.putIfAbsent(m.getTeam2().getId(), new TeamAccumulator(m.getTeam2()));
        }

        int winPts = tournament.getWinPoints() != null ? tournament.getWinPoints() : 2;
        int tiePts = tournament.getTiePoints() != null ? tournament.getTiePoints() : 1;
        int nrPts = tournament.getNoResultPoints() != null ? tournament.getNoResultPoints() : 1;
        int lossPts = tournament.getLossPoints() != null ? tournament.getLossPoints() : 0;

        int remainingLeagueMatches = 0;
        for (Match m : leagueMatches) {
            String status = m.getStatus() != null ? m.getStatus().toUpperCase(Locale.ENGLISH) : "UPCOMING";
            if ("UPCOMING".equals(status) || "LIVE".equals(status)) {
                remainingLeagueMatches++;
                continue;
            }
            if ("CANCELLED".equals(status)) {
                continue;
            }

            TeamAccumulator t1 = table.get(m.getTeam1().getId());
            TeamAccumulator t2 = table.get(m.getTeam2().getId());

            if ("NO_RESULT".equals(status) || "ABANDONED".equals(status)) {
                t1.played++; t1.noResult++; t1.points += nrPts;
                t2.played++; t2.noResult++; t2.points += nrPts;
                continue;
            }

            if ("COMPLETED".equals(status)) {
                String summaryLower = m.getResultSummary() != null ? m.getResultSummary().toLowerCase(Locale.ENGLISH) : "";
                if (summaryLower.contains("no result") || summaryLower.contains("abandoned")) {
                    t1.played++; t1.noResult++; t1.points += nrPts;
                    t2.played++; t2.noResult++; t2.points += nrPts;
                    continue;
                }

                t1.played++;
                t2.played++;

                String winner = m.getWinningTeamName();
                if (winner != null && winner.equalsIgnoreCase(m.getTeam1().getName())) {
                    t1.won++; t1.points += winPts;
                    t2.lost++; t2.points += lossPts;
                } else if (winner != null && winner.equalsIgnoreCase(m.getTeam2().getName())) {
                    t2.won++; t2.points += winPts;
                    t1.lost++; t1.points += lossPts;
                } else if (summaryLower.contains("tie")) {
                    t1.tied++; t1.points += tiePts;
                    t2.tied++; t2.points += tiePts;
                } else {
                    t1.noResult++; t1.points += nrPts;
                    t2.noResult++; t2.points += nrPts;
                }

                applyNetRunRate(m, t1, t2, tournament.isExcludeNoResultFromNrr());
            }
        }

        List<TeamAccumulator> sorted = new ArrayList<>(table.values());
        Comparator<TeamAccumulator> comparator = "WINS_THEN_NRR".equalsIgnoreCase(tournament.getTieBreakerRule())
            ? Comparator.comparingInt((TeamAccumulator a) -> a.points).reversed()
                .thenComparing(Comparator.comparingInt((TeamAccumulator a) -> a.won).reversed())
                .thenComparing(Comparator.comparingDouble(TeamAccumulator::computeNrr).reversed())
            : Comparator.comparingInt((TeamAccumulator a) -> a.points).reversed()
                .thenComparing(Comparator.comparingDouble(TeamAccumulator::computeNrr).reversed())
                .thenComparing(Comparator.comparingInt((TeamAccumulator a) -> a.won).reversed());
        sorted.sort(comparator.thenComparing(a -> a.team.getName()));

        int qualifiersCount = tournament.getQualifiersCount() != null ? tournament.getQualifiersCount() : 4;
        boolean leagueFinished = remainingLeagueMatches == 0 && !leagueMatches.isEmpty();

        List<PointsTableDto.StandingRowDto> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            TeamAccumulator acc = sorted.get(i);
            int position = i + 1;
            double nrr = Math.round(acc.computeNrr() * 1000.0) / 1000.0;
            String nrrFormatted = (nrr >= 0 ? "+" : "") + String.format(Locale.ENGLISH, "%.3f", nrr);

            String qualStatus;
            if (leagueFinished) {
                qualStatus = position <= qualifiersCount ? "QUALIFIED" : "ELIMINATED";
            } else {
                qualStatus = position <= qualifiersCount ? "IN_CONTENTION" : "IN_CONTENTION";
                if (sorted.size() > qualifiersCount && remainingLeagueMatches == 0) {
                    qualStatus = position <= qualifiersCount ? "QUALIFIED" : "ELIMINATED";
                }
            }

            List<TournamentStandingSnapshot> history = snapshotRepository
                .findByTournamentIdAndTeamIdOrderByRecordedAtAsc(tournamentId, acc.team.getId());
            Integer prevPos = history.size() >= 2 ? history.get(history.size() - 2).getPosition() : null;
            Integer movement = prevPos != null ? prevPos - position : null;

            rows.add(new PointsTableDto.StandingRowDto(
                position,
                acc.team.getId(),
                acc.team.getName(),
                acc.team.getShortName(),
                acc.played,
                acc.won,
                acc.lost,
                acc.tied,
                acc.noResult,
                acc.points,
                nrr,
                nrrFormatted,
                acc.runsScored,
                Math.round(acc.oversFaced * 100.0) / 100.0,
                acc.runsConceded,
                Math.round(acc.oversBowled * 100.0) / 100.0,
                qualStatus,
                prevPos,
                movement
            ));
        }

        return new PointsTableDto(
            tournament.getId(),
            tournament.getName(),
            tournament.getTournamentType(),
            winPts,
            tiePts,
            nrPts,
            lossPts,
            qualifiersCount,
            tournament.getTieBreakerRule(),
            tournament.isExcludeNoResultFromNrr(),
            rows
        );
    }

    @Transactional
    public void recordStandingsSnapshotAndBroadcast(Long tournamentId, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        recordStandingsSnapshotAndBroadcast(tournamentId);
    }

    @Transactional
    public void recordStandingsSnapshotAndBroadcast(Long tournamentId) {
        PointsTableDto table = getPointsTable(tournamentId);
        Tournament tournament = tournamentRepository.findById(tournamentId).orElse(null);
        if (tournament != null) {
            Instant now = Instant.now();
            Map<Long, Team> teamMap = new HashMap<>();
            tournament.getTeams().forEach(t -> teamMap.put(t.getId(), t));
            matchRepository.findByTournamentIdOrderByMatchDateAscMatchTimeAsc(tournamentId).forEach(m -> {
                teamMap.putIfAbsent(m.getTeam1().getId(), m.getTeam1());
                teamMap.putIfAbsent(m.getTeam2().getId(), m.getTeam2());
            });

            for (PointsTableDto.StandingRowDto row : table.standings()) {
                Team team = teamMap.get(row.teamId());
                if (team == null) continue;
                TournamentStandingSnapshot snap = new TournamentStandingSnapshot();
                snap.setTournament(tournament);
                snap.setTeam(team);
                snap.setPosition(row.position());
                snap.setPoints(row.points());
                snap.setNetRunRate(row.nrr());
                snap.setRecordedAt(now);
                snapshotRepository.save(snap);
            }
        }
        messagingTemplate.convertAndSend("/topic/tournaments/" + tournamentId + "/standings", table);
    }

    @Transactional(readOnly = true)
    public TournamentOverviewDto getOverview(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));

        PointsTableDto table = getPointsTable(tournamentId);
        List<TournamentFixtureDto> fixtures = fixtureService.getTournamentFixtures(tournamentId, null, null, null);

        int played = (int) fixtures.stream().filter(f -> "COMPLETED".equalsIgnoreCase(f.status())).count();
        int remaining = (int) fixtures.stream()
            .filter(f -> "UPCOMING".equalsIgnoreCase(f.status()) || "LIVE".equalsIgnoreCase(f.status()))
            .count();
        int total = played + remaining;
        int progress = total > 0 ? Math.round((played * 100.0f) / total) : 0;

        List<TournamentFixtureDto> upcoming = fixtures.stream()
            .filter(f -> "UPCOMING".equalsIgnoreCase(f.status()) || "LIVE".equalsIgnoreCase(f.status()))
            .limit(5)
            .toList();

        List<TournamentFixtureDto> results = fixtures.stream()
            .filter(f -> "COMPLETED".equalsIgnoreCase(f.status()))
            .sorted(Comparator.comparing(TournamentFixtureDto::matchDate).reversed())
            .limit(5)
            .toList();

        return new TournamentOverviewDto(
            tournament.getId(),
            tournament.getName(),
            tournament.getStatus(),
            tournament.getTournamentType(),
            Math.max(tournament.getTeams().size(), table.standings().size()),
            played,
            remaining,
            total,
            progress,
            table.standings().stream().limit(4).toList(),
            upcoming,
            results
        );
    }

    @Transactional(readOnly = true)
    public KnockoutBracketDto getBracket(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));

        List<Match> matches = matchRepository.findByTournamentIdOrderByMatchDateAscMatchTimeAsc(tournamentId);
        List<KnockoutBracketDto.BracketRoundDto> rounds = new ArrayList<>();

        addRoundIfPresent(rounds, matches, "QUARTER_FINAL", "Quarter-Finals", "Semi-Finals");
        addRoundIfPresent(rounds, matches, "SEMI_FINAL", "Semi-Finals", "Final");
        addRoundIfPresent(rounds, matches, "FINAL", "Final", "Champion");

        String champion = matches.stream()
            .filter(m -> "FINAL".equalsIgnoreCase(m.getStage()) && "COMPLETED".equalsIgnoreCase(m.getStatus()))
            .map(Match::getWinningTeamName)
            .filter(name -> name != null && !name.isBlank())
            .findFirst()
            .orElse(null);

        return new KnockoutBracketDto(
            tournament.getId(),
            tournament.getName(),
            tournament.getTournamentType(),
            rounds,
            champion
        );
    }

    @Transactional
    public List<TournamentFixtureDto> advanceKnockoutRound(Long tournamentId, AdvanceKnockoutRequest req) {
        return advanceKnockoutRound(tournamentId, req, null);
    }

    @Transactional
    public List<TournamentFixtureDto> advanceKnockoutRound(
        Long tournamentId,
        AdvanceKnockoutRequest req,
        Authentication authentication
    ) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }

        List<Match> allMatches = matchRepository.findByTournamentIdOrderByMatchDateAscMatchTimeAsc(tournamentId);
        String fromStage = (req != null && req.fromStage() != null && !req.fromStage().isBlank())
            ? req.fromStage().trim().toUpperCase(Locale.ENGLISH)
            : detectCurrentStage(allMatches);

        LocalDate matchDate = (req != null && req.matchDate() != null) ? req.matchDate() : tournament.getEndDate();
        String matchTime = (req != null && req.matchTime() != null && !req.matchTime().isBlank())
            ? req.matchTime().trim()
            : "19:30";
        String venue = (req != null && req.venue() != null && !req.venue().isBlank())
            ? req.venue().trim()
            : tournament.getLocation();
        int overs = (req != null && req.overs() != null)
            ? req.overs()
            : ("ODI".equalsIgnoreCase(tournament.getFormat()) ? 50 : 20);

        List<Team> advancing = new ArrayList<>();
        String targetStage;

        if ("LEAGUE".equals(fromStage)) {
            List<Match> leagueMatches = allMatches.stream()
                .filter(m -> m.getStage() == null || !KNOCKOUT_STAGES.contains(m.getStage().toUpperCase(Locale.ENGLISH)))
                .toList();
            if (leagueMatches.isEmpty()) {
                throw new IllegalArgumentException("No league matches exist to qualify teams from");
            }
            boolean hasUnfinished = leagueMatches.stream()
                .anyMatch(m -> "UPCOMING".equalsIgnoreCase(m.getStatus()) || "LIVE".equalsIgnoreCase(m.getStatus()));
            if (hasUnfinished) {
                throw new IllegalArgumentException("Cannot qualify teams until all league matches are completed or concluded");
            }
            PointsTableDto table = getPointsTable(tournamentId);
            int qualifiers = tournament.getQualifiersCount() != null ? tournament.getQualifiersCount() : 4;
            if (table.standings().size() < qualifiers || qualifiers < 2) {
                throw new IllegalArgumentException("Insufficient teams in standings to qualify top " + qualifiers);
            }
            targetStage = qualifiers >= 8 ? "QUARTER_FINAL" : (qualifiers >= 4 ? "SEMI_FINAL" : "FINAL");
            Map<Long, Team> teamMap = new HashMap<>();
            tournament.getTeams().forEach(t -> teamMap.put(t.getId(), t));
            for (int i = 0; i < qualifiers; i++) {
                Long tid = table.standings().get(i).teamId();
                Team t = teamMap.get(tid);
                if (t == null) {
                    t = teamRepository.findById(tid)
                        .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + tid));
                }
                advancing.add(t);
            }
        } else if ("QUARTER_FINAL".equals(fromStage) || "SEMI_FINAL".equals(fromStage)) {
            targetStage = "QUARTER_FINAL".equals(fromStage) ? "SEMI_FINAL" : "FINAL";
            List<Match> stageMatches = allMatches.stream()
                .filter(m -> fromStage.equalsIgnoreCase(m.getStage()))
                .toList();
            if (stageMatches.isEmpty()) {
                throw new IllegalArgumentException("No " + fromStage + " matches found to advance from");
            }
            for (Match m : stageMatches) {
                if (!"COMPLETED".equalsIgnoreCase(m.getStatus()) || m.getWinningTeamName() == null || m.getWinningTeamName().isBlank()) {
                    throw new IllegalArgumentException("Cannot advance: all " + fromStage + " matches must be completed with confirmed winners");
                }
                Team winner = m.getWinningTeamName().equalsIgnoreCase(m.getTeam1().getName()) ? m.getTeam1() : m.getTeam2();
                advancing.add(winner);
            }
        } else {
            throw new IllegalArgumentException("Cannot advance from stage: " + fromStage);
        }

        boolean targetExists = allMatches.stream().anyMatch(m -> targetStage.equalsIgnoreCase(m.getStage()));
        if (targetExists) {
            throw new IllegalArgumentException(targetStage + " fixtures already exist for this tournament");
        }
        if (advancing.size() < 2) {
            throw new IllegalArgumentException("At least 2 qualified teams are required for " + targetStage);
        }

        List<Match> created = new ArrayList<>();
        int num = allMatches.size() + 1;
        // Pair 1 vs N, 2 vs N-1 for LEAGUE seeding, or adjacent winners for bracket rounds
        int pairs = advancing.size() / 2;
        for (int i = 0; i < pairs; i++) {
            Team t1 = advancing.get("LEAGUE".equals(fromStage) ? i : i * 2);
            Team t2 = advancing.get("LEAGUE".equals(fromStage) ? (advancing.size() - 1 - i) : i * 2 + 1);
            Match m = new Match();
            m.setTournament(tournament);
            m.setTeam1(t1);
            m.setTeam2(t2);
            m.setMatchTitle(targetStage.replace('_', ' ') + ": " + t1.getShortCode() + " vs " + t2.getShortCode());
            m.setFormat(tournament.getFormat());
            m.setOvers(overs);
            m.setMatchDate(matchDate);
            m.setMatchTime(matchTime);
            m.setVenue(venue);
            m.setStatus("UPCOMING");
            m.setStage(targetStage);
            m.setFixtureNumber(num++);
            created.add(m);
        }

        return matchRepository.saveAll(created).stream().map(fixtureService::toDto).toList();
    }

    private String detectCurrentStage(List<Match> allMatches) {
        boolean hasSf = allMatches.stream().anyMatch(m -> "SEMI_FINAL".equalsIgnoreCase(m.getStage()));
        if (hasSf) return "SEMI_FINAL";
        boolean hasQf = allMatches.stream().anyMatch(m -> "QUARTER_FINAL".equalsIgnoreCase(m.getStage()));
        if (hasQf) return "QUARTER_FINAL";
        return "LEAGUE";
    }

    private void addRoundIfPresent(
        List<KnockoutBracketDto.BracketRoundDto> rounds,
        List<Match> matches,
        String stage,
        String label,
        String nextRoundLabel
    ) {
        List<KnockoutBracketDto.BracketMatchDto> stageMatches = matches.stream()
            .filter(m -> stage.equalsIgnoreCase(m.getStage()))
            .map(m -> new KnockoutBracketDto.BracketMatchDto(
                m.getId(),
                m.getFixtureNumber(),
                m.getMatchTitle() != null ? m.getMatchTitle() : m.getTeam1().getShortName() + " vs " + m.getTeam2().getShortName(),
                m.getTeam1().getName(),
                m.getTeam1().getShortName(),
                m.getTeam2().getName(),
                m.getTeam2().getShortName(),
                m.getStatus(),
                "COMPLETED".equalsIgnoreCase(m.getStatus()) ? m.getWinningTeamName() : null,
                m.getResultSummary(),
                nextRoundLabel
            ))
            .toList();

        if (!stageMatches.isEmpty()) {
            rounds.add(new KnockoutBracketDto.BracketRoundDto(stage, label, stageMatches));
        }
    }

    private void applyNetRunRate(Match match, TeamAccumulator t1, TeamAccumulator t2, boolean excludeNoResult) {
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
        if (inningsList.size() < 2) {
            return;
        }
        boolean allCompleted = inningsList.stream().allMatch(i -> "COMPLETED".equalsIgnoreCase(i.getStatus()));
        if (!allCompleted && excludeNoResult) {
            return;
        }

        for (Innings inn : inningsList) {
            double overs = computeEffectiveOvers(inn);
            if (overs <= 0) continue;

            long batId = inn.getBattingTeam().getId();
            long bowlId = inn.getBowlingTeam().getId();
            int runs = inn.getTotalRuns();

            if (batId == t1.team.getId()) {
                t1.runsScored += runs;
                t1.oversFaced += overs;
            } else if (batId == t2.team.getId()) {
                t2.runsScored += runs;
                t2.oversFaced += overs;
            }

            if (bowlId == t1.team.getId()) {
                t1.runsConceded += runs;
                t1.oversBowled += overs;
            } else if (bowlId == t2.team.getId()) {
                t2.runsConceded += runs;
                t2.oversBowled += overs;
            }
        }
    }

    /**
     * Official cricket NRR rule: if a team is bowled out (10 wickets) before completing its
     * allocated overs, it is deemed to have faced its full overs quota (oversLimit).
     */
    private double computeEffectiveOvers(Innings inn) {
        if (inn.getTotalWickets() >= 10 && inn.getOversLimit() != null && inn.getOversLimit() > 0) {
            return inn.getOversLimit();
        }
        return inn.getTotalLegalBalls() / 6.0;
    }

    private static class TeamAccumulator {
        final Team team;
        int played = 0;
        int won = 0;
        int lost = 0;
        int tied = 0;
        int noResult = 0;
        int points = 0;
        int runsScored = 0;
        double oversFaced = 0.0;
        int runsConceded = 0;
        double oversBowled = 0.0;

        TeamAccumulator(Team team) {
            this.team = team;
        }

        double computeNrr() {
            double forRate = oversFaced > 0 ? runsScored / oversFaced : 0.0;
            double againstRate = oversBowled > 0 ? runsConceded / oversBowled : 0.0;
            return forRate - againstRate;
        }
    }
}

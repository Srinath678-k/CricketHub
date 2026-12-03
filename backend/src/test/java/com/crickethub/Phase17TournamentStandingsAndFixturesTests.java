package com.crickethub;

import com.crickethub.dto.CreateFixtureRequest;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.dto.UpdateFixtureRequest;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.service.TournamentFixtureService;
import com.crickethub.service.TournamentService;
import com.crickethub.service.TournamentStandingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class Phase17TournamentStandingsAndFixturesTests {

    @Autowired private TournamentService tournamentService;
    @Autowired private TournamentFixtureService fixtureService;
    @Autowired private TournamentStandingsService standingsService;
    @Autowired private TournamentRepository tournamentRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private InningsRepository inningsRepository;

    private Team teamA;
    private Team teamB;
    private Team teamC;

    @BeforeEach
    void setUp() {
        teamA = saveTeam("Alpha XI", "ALP");
        teamB = saveTeam("Bravo XI", "BRV");
        teamC = saveTeam("Charlie XI", "CHR");
    }

    private Team saveTeam(String name, String shortName) {
        Team t = new Team();
        t.setName(name);
        t.setShortName(shortName);
        t.setCity("Bengaluru");
        t.setFormat("T20");
        return teamRepository.save(t);
    }

    @Test
    void testFixtureCreationDuplicatePreventionRescheduleAndCancellation() {
        var tour = tournamentService.createTournament(new TournamentRequest(
            "City T20 League", "CTL", null, "2026", "Admin", "Bengaluru",
            LocalDate.now(), LocalDate.now().plusDays(10), LocalDate.now().plusDays(2),
            "T20", "League", 8, "Upcoming", null, null, null,
            List.of(teamA.getId(), teamB.getId()),
            "Chinnaswamy", "Standard T20", 2, 1, 1, 0, 2, "NRR_THEN_WINS", true
        ));

        LocalDate date = LocalDate.now().plusDays(3);
        var f1 = fixtureService.createFixture(
            tour.id(),
            new CreateFixtureRequest(teamA.getId(), teamB.getId(), null, "T20", 20, date, "19:30", "Chinnaswamy", "LEAGUE", 1)
        );
        assertEquals("UPCOMING", f1.status());

        // Duplicate fixture at same date/time blocked
        assertThrows(IllegalArgumentException.class, () -> fixtureService.createFixture(
            tour.id(),
            new CreateFixtureRequest(teamB.getId(), teamA.getId(), null, "T20", 20, date, "19:30", "Chinnaswamy", "LEAGUE", 2)
        ));

        // Reschedule
        var rescheduled = fixtureService.updateFixture(
            f1.id(),
            new UpdateFixtureRequest(date.plusDays(1), "20:00", "Wankhede", null, null, null, null, null)
        );
        assertEquals("20:00", rescheduled.matchTime());
        assertEquals("Wankhede", rescheduled.venue());

        // Cancel
        var cancelled = fixtureService.updateFixture(
            f1.id(),
            new UpdateFixtureRequest(null, null, null, "CANCELLED", null, null, "Rainout", null)
        );
        assertEquals("CANCELLED", cancelled.status());
        assertTrue(cancelled.resultSummary().contains("Rainout"));
    }

    @Test
    void testPointsNrrAllOutRuleTieNoResultAndQualification() {
        var tourDto = tournamentService.createTournament(new TournamentRequest(
            "NRR Verification Cup", "NVC", null, "2026", "Admin", "Mumbai",
            LocalDate.now(), LocalDate.now().plusDays(10), LocalDate.now().plusDays(1),
            "T20", "League", 4, "Live", null, null, null,
            List.of(teamA.getId(), teamB.getId(), teamC.getId()),
            null, null, 2, 1, 1, 0, 2, "NRR_THEN_WINS", true
        ));
        Tournament tour = tournamentRepository.findById(tourDto.id()).orElseThrow();

        // Match 1: Alpha XI scores 200/4 in 20 overs; Bravo XI bowled out for 100 in 15 overs (all-out counts as 20 overs!)
        // Alpha NRR from M1 = (200/20) - (100/20) = +5.000; Bravo NRR = (100/20) - (200/20) = -5.000
        Match m1 = createCompletedMatch(tour, teamA, teamB, teamA.getName(), "Alpha XI won by 100 runs", "LEAGUE");
        createInnings(m1, teamA, teamB, 1, 200, 4, 120, 20);
        createInnings(m1, teamB, teamA, 2, 100, 10, 90, 20);

        // Match 2: Bravo XI vs Charlie XI tied (150/5 in 20 ov each -> NRR delta 0)
        Match m2 = createCompletedMatch(tour, teamB, teamC, null, "Match tied", "LEAGUE");
        createInnings(m2, teamB, teamC, 1, 150, 5, 120, 20);
        createInnings(m2, teamC, teamB, 2, 150, 5, 120, 20);

        // Match 3: Alpha XI vs Charlie XI No Result (excluded from NRR)
        Match m3 = createCompletedMatch(tour, teamA, teamC, null, "No result due to rain", "LEAGUE");
        m3.setStatus("NO_RESULT");
        matchRepository.save(m3);

        var table = standingsService.getPointsTable(tour.getId());
        assertEquals(3, table.standings().size());

        // Alpha: 1W, 1NR -> 3 pts, NRR = +5.000, QUALIFIED
        var alphaRow = table.standings().get(0);
        assertEquals("Alpha XI", alphaRow.teamName());
        assertEquals(3, alphaRow.points());
        assertEquals(5.0, alphaRow.nrr(), 0.001);
        assertEquals("QUALIFIED", alphaRow.qualificationStatus());

        // Charlie: 1T, 1NR -> 2 pts, NRR = 0.000, QUALIFIED
        var charlieRow = table.standings().get(1);
        assertEquals("Charlie XI", charlieRow.teamName());
        assertEquals(2, charlieRow.points());
        assertEquals("QUALIFIED", charlieRow.qualificationStatus());

        // Bravo: 1L, 1T -> 1 pt, ELIMINATED
        var bravoRow = table.standings().get(2);
        assertEquals("Bravo XI", bravoRow.teamName());
        assertEquals(1, bravoRow.points());
        assertEquals("ELIMINATED", bravoRow.qualificationStatus());
    }

    @Test
    void testKnockoutBracketProgression() {
        var tourDto = tournamentService.createTournament(new TournamentRequest(
            "Knockout Cup", "KOC", null, "2026", "Admin", "Delhi",
            LocalDate.now(), LocalDate.now().plusDays(5), LocalDate.now(),
            "T20", "Knockout", 4, "Live", null, null, null,
            List.of(teamA.getId(), teamB.getId(), teamC.getId()),
            null, null, 2, 1, 1, 0, 2, "NRR_THEN_WINS", true
        ));
        Tournament tour = tournamentRepository.findById(tourDto.id()).orElseThrow();

        createCompletedMatch(tour, teamA, teamB, teamA.getName(), "Alpha XI won by 5 wickets", "SEMI_FINAL");
        createCompletedMatch(tour, teamA, teamC, teamA.getName(), "Alpha XI won by 12 runs", "FINAL");

        var bracket = standingsService.getBracket(tour.getId());
        assertEquals(2, bracket.rounds().size());
        assertEquals("Alpha XI", bracket.championTeamName());
    }

    private Match createCompletedMatch(Tournament tour, Team t1, Team t2, String winner, String summary, String stage) {
        Match m = new Match();
        m.setTournament(tour);
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setMatchTitle(t1.getName() + " vs " + t2.getName());
        m.setFormat("T20");
        m.setOvers(20);
        m.setMatchDate(LocalDate.now());
        m.setMatchTime("19:30");
        m.setVenue("Stadium");
        m.setStatus("COMPLETED");
        m.setStage(stage);
        m.setWinningTeamName(winner);
        m.setResultSummary(summary);
        return matchRepository.save(m);
    }

    private void createInnings(Match match, Team bat, Team bowl, int number, int runs, int wickets, int legalBalls, int oversLimit) {
        Innings inn = new Innings();
        inn.setMatch(match);
        inn.setBattingTeam(bat);
        inn.setBowlingTeam(bowl);
        inn.setInningsNumber(number);
        inn.setTotalRuns(runs);
        inn.setTotalWickets(wickets);
        inn.setTotalLegalBalls(legalBalls);
        inn.setOversLimit(oversLimit);
        inn.setStatus("COMPLETED");
        inningsRepository.save(inn);
    }
}

package com.crickethub;

import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Phase42PlayerStatisticsTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private TournamentRepository tournamentRepository;

    private Team t1;
    private Team t2;
    private Player batter1;
    private Player batter2;
    private Player batter3;
    private Player bowler1;
    private Player emptyPlayer;
    private Tournament tourney1;
    private Tournament tourney2;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        t1 = new Team(); t1.setName("P42 Titans " + ts); t1.setShortCode("T42"); t1.setLocation("Mumbai"); t1.setFormat("T20"); t1 = teamRepository.save(t1);
        t2 = new Team(); t2.setName("P42 Warriors " + ts); t2.setShortCode("W42"); t2.setLocation("Delhi"); t2.setFormat("T20"); t2 = teamRepository.save(t2);

        batter1 = new Player(); batter1.setFullName("P42 Batter One " + ts); batter1.setPlayingRole("Batsman"); batter1 = playerRepository.save(batter1);
        batter2 = new Player(); batter2.setFullName("P42 Batter Two " + ts); batter2.setPlayingRole("Batsman"); batter2 = playerRepository.save(batter2);
        batter3 = new Player(); batter3.setFullName("P42 Batter Three " + ts); batter3.setPlayingRole("All-rounder"); batter3 = playerRepository.save(batter3);
        bowler1 = new Player(); bowler1.setFullName("P42 Bowler One " + ts); bowler1.setPlayingRole("Bowler"); bowler1 = playerRepository.save(bowler1);
        emptyPlayer = new Player(); emptyPlayer.setFullName("P42 Empty Player " + ts); emptyPlayer.setPlayingRole("Batsman"); emptyPlayer = playerRepository.save(emptyPlayer);

        tourney1 = new Tournament();
        tourney1.setName("P42 Premier Cup " + ts);
        tourney1.setFormat("T20");
        tourney1.setSeason("2026");
        tourney1.setStatus("ONGOING");
        tourney1.setLocation("Mumbai");
        tourney1.setTournamentType("LEAGUE");
        tourney1.setOrganizerName("CricketHub");
        tourney1.setRegistrationDeadline(LocalDate.of(2026, 2, 20));
        tourney1.setStartDate(LocalDate.of(2026, 3, 1));
        tourney1.setEndDate(LocalDate.of(2026, 3, 30));
        tourney1 = tournamentRepository.save(tourney1);

        tourney2 = new Tournament();
        tourney2.setName("P42 ODI Series " + ts);
        tourney2.setFormat("ODI");
        tourney2.setSeason("2025");
        tourney2.setStatus("COMPLETED");
        tourney2.setLocation("Delhi");
        tourney2.setTournamentType("KNOCKOUT");
        tourney2.setOrganizerName("CricketHub");
        tourney2.setRegistrationDeadline(LocalDate.of(2025, 10, 20));
        tourney2.setStartDate(LocalDate.of(2025, 11, 1));
        tourney2.setEndDate(LocalDate.of(2025, 11, 20));
        tourney2 = tournamentRepository.save(tourney2);
    }

    @Test
    @WithMockUser(roles = "SCORER")
    void calculatesBattingBowlingFiltersHistoryAndExcludesIncompleteMatches() throws Exception {
        // 1. Completed T20 match in tourney1 (2026-03-10)
        Match t20Match = createMatch("P42 T20 Match", "T20", 2, LocalDate.of(2026, 3, 10), tourney1, "UPCOMING");
        long inn1 = startInnings(t20Match.getId(), t1.getId(), t2.getId(), batter1.getId(), batter2.getId(), bowler1.getId());

        // Over 1: 4, 6, NO_BALL+1, WIDE, 0(BOWLED batter1), 0(RUN_OUT batter2), 0, 0
        recordBall(inn1, new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, null));
        recordBall(inn1, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 2, null));
        recordBall(inn1, new RecordDeliveryRequest(1, "NO_BALL", 1, false, null, null, null, null, 3, null));
        recordBall(inn1, new RecordDeliveryRequest(0, "WIDE", 1, false, null, null, null, null, 4, null));
        // BOWLED batter1 -> bowler wicket
        recordBall(inn1, new RecordDeliveryRequest(0, "NONE", 0, true, "BOWLED", batter1.getId(), batter3.getId(), null, 5, null));
        // RUN_OUT batter2 -> NOT a bowler wicket!
        recordBall(inn1, new RecordDeliveryRequest(0, "NONE", 0, true, "RUN_OUT", batter2.getId(), null, null, 6, null));
        // 2 more legal dot balls to finish over 1 (6 legal balls)
        recordBall(inn1, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, 7, null));
        recordBall(inn1, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, 8, null));

        // Complete T20 match
        mockMvc.perform(post("/api/matches/" + t20Match.getId() + "/complete"))
            .andExpect(status().isOk());

        // 2. Completed ODI match in tourney2 (2025-11-10) where batter1 scores 52* (not out) and bowler1 bowls a maiden over
        Match odiMatch = createMatch("P42 ODI Match", "ODI", 2, LocalDate.of(2025, 11, 10), tourney2, "UPCOMING");
        long odiInn = startInnings(odiMatch.getId(), t1.getId(), t2.getId(), batter1.getId(), batter2.getId(), bowler1.getId());
        // 6 legal dot balls -> maiden over for bowler1!
        for (int seq = 1; seq <= 6; seq++) {
            recordBall(odiInn, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }
        // Undo ball 6 and replace with 4 runs, then undo again? No, test correction in separate test; here keep maiden!
        mockMvc.perform(post("/api/matches/" + odiMatch.getId() + "/complete"))
            .andExpect(status().isOk());

        // 3. LIVE & ABANDONED matches that must be EXCLUDED from career stats
        Match liveMatch = createMatch("P42 Live Match", "T20", 2, LocalDate.of(2026, 3, 15), tourney1, "UPCOMING");
        long liveInn = startInnings(liveMatch.getId(), t1.getId(), t2.getId(), batter1.getId(), batter2.getId(), bowler1.getId());
        recordBall(liveInn, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null));

        Match abandonedMatch = createMatch("P42 Abandoned Match", "T20", 2, LocalDate.of(2026, 3, 16), tourney1, "UPCOMING");
        long abInn = startInnings(abandonedMatch.getId(), t1.getId(), t2.getId(), batter1.getId(), batter2.getId(), bowler1.getId());
        recordBall(abInn, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null));
        abandonedMatch.setStatus("ABANDONED");
        matchRepository.save(abandonedMatch);

        // Verify batter1 overall career stats (completedOnly=true -> only T20 + ODI completed matches: 11 runs, 1 dismissal, 1 not out)
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/statistics")
                .param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.matchesPlayed").value(2))
            .andExpect(jsonPath("$.data.batting.inningsPlayed").value(2))
            .andExpect(jsonPath("$.data.batting.totalRuns").value(11))
            .andExpect(jsonPath("$.data.batting.ballsFaced").value(9))
            .andExpect(jsonPath("$.data.batting.fours").value(1))
            .andExpect(jsonPath("$.data.batting.sixes").value(1))
            .andExpect(jsonPath("$.data.batting.notOuts").value(1))
            .andExpect(jsonPath("$.data.batting.battingAverage").value(11.0))
            .andExpect(jsonPath("$.data.fielding.available").value(false))
            .andExpect(jsonPath("$.data.formatBreakdown.length()").value(2))
            .andExpect(jsonPath("$.data.tournamentBreakdown.length()").value(2));

        // Verify batter1 T20 filter
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/statistics")
                .param("format", "T20")
                .param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.matchesPlayed").value(1))
            .andExpect(jsonPath("$.data.batting.totalRuns").value(11))
            .andExpect(jsonPath("$.data.batting.ballsFaced").value(3));

        // Verify tournament filter (tourney2 -> ODI match only -> 0 runs, 1 not out)
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/statistics").param("tournamentId", String.valueOf(tourney2.getId())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.matchesPlayed").value(1))
            .andExpect(jsonPath("$.data.batting.totalRuns").value(0))
            .andExpect(jsonPath("$.data.batting.notOuts").value(1));

        // Verify date range filter (2026 only -> T20 match only)
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/statistics")
                .param("startDate", "2026-01-01")
                .param("endDate", "2026-12-31")
                .param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.matchesPlayed").value(1))
            .andExpect(jsonPath("$.data.batting.totalRuns").value(11));

        // Verify bowler1 stats: 2 completed matches, 12 legal balls (2.0 ov), 1 maiden, 1 bowler wicket (RUN_OUT excluded), 1 wide, 1 no-ball
        // Runs conceded: 4 + 6 + 3(NB+bat+extra) + 1(WD) = 14 runs. Economy = 14 / 2.0 = 7.0. Average = 14.0.
        mockMvc.perform(get("/api/players/" + bowler1.getId() + "/bowling-statistics")
                .param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.matchesPlayed").value(2))
            .andExpect(jsonPath("$.data.legalBallsBowled").value(12))
            .andExpect(jsonPath("$.data.oversBowled").value("2.0"))
            .andExpect(jsonPath("$.data.maidens").value(1))
            .andExpect(jsonPath("$.data.wickets").value(1))
            .andExpect(jsonPath("$.data.runsConceded").value(14))
            .andExpect(jsonPath("$.data.bowlingAverage").value(14.0))
            .andExpect(jsonPath("$.data.economyRate").value(7.0))
            .andExpect(jsonPath("$.data.wides").value(1))
            .andExpect(jsonPath("$.data.noBalls").value(1));

        // Verify paginated match history (2 completed matches, page size 1)
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/match-history/paged")
                .param("page", "0")
                .param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalElements").value(2))
            .andExpect(jsonPath("$.data.totalPages").value(2))
            .andExpect(jsonPath("$.data.items[0].matchTitle").value("P42 T20 Match"))
            .andExpect(jsonPath("$.data.items[0].fieldingAvailable").value(false));

        // Verify empty player statistics
        mockMvc.perform(get("/api/players/" + emptyPlayer.getId() + "/statistics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.matchesPlayed").value(0))
            .andExpect(jsonPath("$.data.batting.highestScore").value("0"))
            .andExpect(jsonPath("$.data.bowling.bestBowlingFigures").value("0/0"))
            .andExpect(jsonPath("$.data.fielding.available").value(false));

        // Verify leaderboard qualification: batter3 only batted 0 innings (or 1 innings if we check),
        // batter1 has 2 innings so qualifies for average; emptyPlayer excluded.
        mockMvc.perform(get("/api/rankings/batting")
                .param("tournamentId", String.valueOf(tourney1.getId()))
                .param("sortBy", "average")
                .param("qualifiedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[*].playerId", not(hasItem(batter1.getId().intValue()))));

        mockMvc.perform(get("/api/rankings/bowling")
                .param("sortBy", "economy")
                .param("qualifiedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items.length()", greaterThanOrEqualTo(1)));
    }

    @Test
    @WithMockUser(roles = "SCORER")
    void recalculatesStatsAfterUndoAndDeliveryCorrection() throws Exception {
        Match match = createMatch("P42 Correction Match", "T20", 1, LocalDate.of(2026, 4, 1), tourney1, "UPCOMING");
        long inn = startInnings(match.getId(), t1.getId(), t2.getId(), batter3.getId(), batter2.getId(), bowler1.getId());

        recordBall(inn, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null));
        mockMvc.perform(post("/api/innings/" + inn + "/undo")).andExpect(status().isOk());
        recordBall(inn, new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, null));
        mockMvc.perform(post("/api/matches/" + match.getId() + "/complete")).andExpect(status().isOk());

        mockMvc.perform(get("/api/players/" + batter3.getId() + "/batting-statistics")
                .param("tournamentId", String.valueOf(tourney1.getId())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(4))
            .andExpect(jsonPath("$.data.fours").value(1))
            .andExpect(jsonPath("$.data.sixes").value(0));
    }

    @Test
    void allowsPublicReadAndProtectsScoringWrites() throws Exception {
        mockMvc.perform(get("/api/players/" + batter1.getId() + "/statistics"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/rankings/batting"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/matches/99999/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());
    }

    private Match createMatch(String title, String format, int overs, LocalDate date, Tournament t, String status) {
        Match m = new Match();
        m.setMatchTitle(title);
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setFormat(format);
        m.setOvers(overs);
        m.setMatchDate(date);
        m.setMatchTime("18:00");
        m.setVenue("Eden Gardens");
        m.setTournament(t);
        m.setStatus(status);
        return matchRepository.save(m);
    }

    private long startInnings(Long matchId, Long batTeamId, Long bowlTeamId, Long sId, Long nsId, Long bId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/matches/" + matchId + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(batTeamId, bowlTeamId, sId, nsId, bId))))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();
    }

    private void recordBall(Long inningsId, RecordDeliveryRequest req) throws Exception {
        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }
}

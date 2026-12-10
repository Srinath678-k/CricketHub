package com.crickethub;

import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TournamentManagementDtos.AdvanceKnockoutRequest;
import com.crickethub.dto.TournamentManagementDtos.GenerateFixturesRequest;
import com.crickethub.dto.TournamentManagementDtos.RegistrationStatusRequest;
import com.crickethub.dto.TournamentManagementDtos.TeamRegistrationRequest;
import com.crickethub.dto.TournamentManagementDtos.TournamentStatusRequest;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TournamentManagementTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private TournamentRepository tournamentRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private InningsRepository inningsRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Team t1;
    private Team t2;
    private Team t3;
    private Team t4;
    private Team inactiveTeam;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        t1 = createTeam("P44 Lions " + ts, "L44", true);
        t2 = createTeam("P44 Tigers " + ts, "T44", true);
        t3 = createTeam("P44 Bears " + ts, "B44", true);
        t4 = createTeam("P44 Wolves " + ts, "W44", true);
        inactiveTeam = createTeam("P44 Inactive " + ts, "I44", false);
    }

    private String createAndLoginUser(String prefix, Role role) throws Exception {
        long ts = System.nanoTime();
        String email = prefix + "_" + ts + "@crickethub.test";
        String rawPass = "Password@123";
        User user = new User();
        user.setFullName(prefix + " User");
        user.setUsername(prefix + "_" + ts);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPass));
        user.setAccountRole(role);
        user.setEmailVerified(true);
        userRepository.save(user);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, rawPass))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(loginRes.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();
    }

    @Test
    void allowsPlayerOrganizerAndAdminButRejectsOtherPlayers() throws Exception {
        TournamentRequest req = buildTournamentRequest("Player Cup " + System.nanoTime(), 4, null);

        // Unauthenticated creation is rejected
        mockMvc.perform(post("/api/tournaments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());

        String ownerJwt = createAndLoginUser("t_owner", Role.PLAYER);
        String otherJwt = createAndLoginUser("t_other", Role.PLAYER);
        String adminJwt = createAndLoginUser("t_admin", Role.ADMIN);

        // Normal PLAYER creates tournament and becomes organizer
        MvcResult createRes = mockMvc.perform(post("/api/tournaments")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.organizerId").isNumber())
            .andReturn();
        long tourneyId = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        // Owner updates tournament and status
        TournamentRequest updReq = buildTournamentRequest("Player Cup Updated " + System.nanoTime(), 4, null);
        mockMvc.perform(put("/api/tournaments/" + tourneyId)
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updReq)))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/status")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TournamentStatusRequest("ONGOING"))))
            .andExpect(status().isOk());

        // Owner creates two teams (becoming captain of both), registers & approves them
        long ownerTeam1Id = objectMapper.readTree(mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRequest(
                    "Owner Lions " + System.nanoTime(), "OLN", null, "India", "Mumbai",
                    null, null, null, "T20", "Club", 18, null
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        long ownerTeam2Id = objectMapper.readTree(mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRequest(
                    "Owner Tigers " + System.nanoTime(), "OTG", null, "India", "Pune",
                    null, null, null, "T20", "Club", 18, null
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        for (long teamId : List.of(ownerTeam1Id, ownerTeam2Id)) {
            mockMvc.perform(post("/api/tournaments/" + tourneyId + "/teams/register")
                    .header("Authorization", "Bearer " + ownerJwt)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(teamId))))
                .andExpect(status().isCreated());
            mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/teams/" + teamId + "/status")
                    .header("Authorization", "Bearer " + ownerJwt)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new RegistrationStatusRequest("APPROVED"))))
                .andExpect(status().isOk());
        }

        GenerateFixturesRequest genReq = new GenerateFixturesRequest(
            "SINGLE_ROUND_ROBIN", LocalDate.of(2026, 5, 2), "19:30", "Wankhede", 20, 1
        );
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/fixtures/preview")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(genReq)))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/standings/recalculate")
                .header("Authorization", "Bearer " + ownerJwt))
            .andExpect(status().isOk());

        // Different normal PLAYER gets 403 on every organizer-only endpoint
        mockMvc.perform(put("/api/tournaments/" + tourneyId)
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updReq)))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/status")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TournamentStatusRequest("ARCHIVED"))))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/teams/" + ownerTeam1Id + "/status")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegistrationStatusRequest("REJECTED"))))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/fixtures/preview")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(genReq)))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/fixtures/generate")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(genReq)))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/standings/recalculate")
                .header("Authorization", "Bearer " + otherJwt))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/knockout/advance")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdvanceKnockoutRequest(null, null, null, null, null))))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/tournaments/" + tourneyId)
                .header("Authorization", "Bearer " + otherJwt))
            .andExpect(status().isForbidden());

        // ADMIN can still manage someone else's tournament
        mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/status")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TournamentStatusRequest("ARCHIVED"))))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void managesCrudRegistrationRoundRobinAndDoubleRoundRobin() throws Exception {
        // 1. Create tournament (maxTeams=3)
        TournamentRequest req = buildTournamentRequest("P44 Tri-Series " + System.nanoTime(), 3, null);
        MvcResult createRes = mockMvc.perform(post("/api/tournaments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();
        long tourneyId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Update tournament
        TournamentRequest updReq = buildTournamentRequest("P44 Tri-Series Updated " + System.nanoTime(), 3, null);
        mockMvc.perform(put("/api/tournaments/" + tourneyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value(updReq.name()));

        // Inactive team rejected
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/teams/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(inactiveTeam.getId()))))
            .andExpect(status().isBadRequest());

        // Register 3 active teams + prevent duplicate registration
        for (Team t : List.of(t1, t2, t3)) {
            mockMvc.perform(post("/api/tournaments/" + tourneyId + "/teams/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(t.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"));
        }
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/teams/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(t1.getId()))))
            .andExpect(status().isConflict());

        // Approve all 3 teams
        for (Team t : List.of(t1, t2, t3)) {
            mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/teams/" + t.getId() + "/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new RegistrationStatusRequest("APPROVED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
        }

        // 4th team registration rejected because maxTeams=3
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/teams/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(t4.getId()))))
            .andExpect(status().isBadRequest());

        // Preview Single Round-Robin for odd team count (3 teams -> 3 matches + 3 BYEs = 6 draft rows)
        GenerateFixturesRequest genReq = new GenerateFixturesRequest(
            "SINGLE_ROUND_ROBIN", LocalDate.of(2026, 5, 2), "19:30", "Wankhede", 20, 1
        );
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/fixtures/preview")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(genReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.approvedTeamsCount").value(3))
            .andExpect(jsonPath("$.data.byeTeams.length()").value(3))
            .andExpect(jsonPath("$.data.fixtures.length()").value(6));

        // Publish Single Round-Robin -> 3 real matches created
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/fixtures/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(genReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.length()").value(3));

        // Cannot hard-delete tournament with matches; must archive
        mockMvc.perform(delete("/api/tournaments/" + tourneyId))
            .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/tournaments/" + tourneyId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TournamentStatusRequest("ARCHIVED"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("ARCHIVED"));

        // Double Round-Robin with 4 even teams -> 12 matches
        TournamentRequest drrTourneyReq = buildTournamentRequest("P44 Double RR " + System.nanoTime(), 4, List.of(t1.getId(), t2.getId(), t3.getId(), t4.getId()));
        MvcResult drrRes = mockMvc.perform(post("/api/tournaments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(drrTourneyReq)))
            .andExpect(status().isCreated())
            .andReturn();
        long drrId = objectMapper.readTree(drrRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/tournaments/" + drrId + "/fixtures/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GenerateFixturesRequest(
                    "DOUBLE_ROUND_ROBIN", LocalDate.of(2026, 5, 2), "19:30", "MCG", 20, 1))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.length()").value(12));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void calculatesPointsNrrAbandonedMatchesRecalculationAndKnockoutProgression() throws Exception {
        TournamentRequest req = buildTournamentRequest("P44 Knockout Cup " + System.nanoTime(), 4, List.of(t1.getId(), t2.getId(), t3.getId(), t4.getId()));
        MvcResult createRes = mockMvc.perform(post("/api/tournaments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();
        long tourneyId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asLong();
        Tournament tournament = tournamentRepository.findById(tourneyId).orElseThrow();

        // League match 1: t1 (100/2 in 10.0 overs) beats t2 (100/10 all-out in 15.0 overs -> 20.0 overs quota!)
        Match m1 = createLeagueMatch(tournament, t1, t2, "COMPLETED", t1.getName(), "Won");
        addInnings(m1, 1, t1, t2, 100, 2, 60, 20);  // 100 / 10.0 = 10.00
        addInnings(m1, 2, t2, t1, 100, 10, 90, 20); // 100 / 20.0 (all out!) = 5.00 -> t1 NRR = +5.000

        // League match 2: t3 vs t4 ABANDONED (1 point each, excluded from NRR)
        createLeagueMatch(tournament, t3, t4, "ABANDONED", null, "Abandoned due to rain");

        // Verify Points Table & NRR
        mockMvc.perform(get("/api/tournaments/" + tourneyId + "/points-table"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.standings[0].teamName").value(t1.getName()))
            .andExpect(jsonPath("$.data.standings[0].points").value(2))
            .andExpect(jsonPath("$.data.standings[0].nrr").value(5.0))
            .andExpect(jsonPath("$.data.standings[1].noResult").value(1))
            .andExpect(jsonPath("$.data.standings[1].points").value(1));

        // Recalculate standings after correcting m1 result (t2 wins instead -> standings update!)
        m1.setWinningTeamName(t2.getName());
        matchRepository.save(m1);
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/standings/recalculate"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.standings[0].teamName").value(t2.getName()))
            .andExpect(jsonPath("$.data.standings[0].points").value(2));

        // Advance League -> Semi-Finals (qualifiersCount = 4 -> 2 Semi-Finals)
        MvcResult sfRes = mockMvc.perform(post("/api/tournaments/" + tourneyId + "/knockout/advance")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdvanceKnockoutRequest("LEAGUE", LocalDate.of(2026, 5, 20), "19:30", "Lord's", 20))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].stage").value("SEMI_FINAL"))
            .andReturn();

        // Advancing to FINAL before Semi-Finals complete must be rejected (400)
        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/knockout/advance")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdvanceKnockoutRequest("SEMI_FINAL", LocalDate.of(2026, 5, 25), "19:30", "Lord's", 20))))
            .andExpect(status().isBadRequest());

        // Complete both Semi-Finals -> Advance to FINAL
        long sf1Id = objectMapper.readTree(sfRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();
        long sf2Id = objectMapper.readTree(sfRes.getResponse().getContentAsString()).path("data").get(1).path("id").asLong();
        Match sf1 = matchRepository.findById(sf1Id).orElseThrow();
        sf1.setStatus("COMPLETED");
        sf1.setWinningTeamName(sf1.getTeam1().getName());
        matchRepository.save(sf1);

        Match sf2 = matchRepository.findById(sf2Id).orElseThrow();
        sf2.setStatus("COMPLETED");
        sf2.setWinningTeamName(sf2.getTeam1().getName());
        matchRepository.save(sf2);

        mockMvc.perform(post("/api/tournaments/" + tourneyId + "/knockout/advance")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdvanceKnockoutRequest("SEMI_FINAL", LocalDate.of(2026, 5, 25), "19:30", "Lord's", 20))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].stage").value("FINAL"));

        // Verify Knockout Bracket endpoint
        mockMvc.perform(get("/api/tournaments/" + tourneyId + "/bracket"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.rounds.length()").value(2));
    }

    private Team createTeam(String name, String shortCode, boolean active) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(shortCode);
        t.setLocation("Mumbai");
        t.setFormat("T20");
        t.setActive(active);
        return teamRepository.save(t);
    }

    private TournamentRequest buildTournamentRequest(String name, int maxTeams, List<Long> teamIds) {
        return new TournamentRequest(
            name, "P44", null, "2026", "CricketHub", "Mumbai",
            LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 30), LocalDate.of(2026, 4, 25),
            "T20", "LEAGUE_KNOCKOUT", maxTeams, "UPCOMING",
            "Free", "admin@crickethub.test", "Test tournament", teamIds,
            "Wankhede", "Standard T20", 2, 1, 1, 0, 4, "NRR_THEN_WINS", true
        );
    }

    private Match createLeagueMatch(Tournament t, Team a, Team b, String status, String winner, String summary) {
        Match m = new Match();
        m.setTournament(t);
        m.setTeam1(a);
        m.setTeam2(b);
        m.setMatchTitle(a.getShortCode() + " vs " + b.getShortCode());
        m.setFormat("T20");
        m.setOvers(20);
        m.setMatchDate(LocalDate.of(2026, 5, 5));
        m.setMatchTime("19:30");
        m.setVenue("Wankhede");
        m.setStatus(status);
        m.setStage("LEAGUE");
        m.setWinningTeamName(winner);
        m.setResultSummary(summary);
        return matchRepository.save(m);
    }

    private void addInnings(Match m, int num, Team bat, Team bowl, int runs, int wickets, int legalBalls, int oversLimit) {
        Innings inn = new Innings();
        inn.setMatch(m);
        inn.setInningsNumber(num);
        inn.setBattingTeam(bat);
        inn.setBowlingTeam(bowl);
        inn.setTotalRuns(runs);
        inn.setTotalWickets(wickets);
        inn.setTotalLegalBalls(legalBalls);
        inn.setOversLimit(oversLimit);
        inn.setStatus("COMPLETED");
        inningsRepository.save(inn);
    }
}

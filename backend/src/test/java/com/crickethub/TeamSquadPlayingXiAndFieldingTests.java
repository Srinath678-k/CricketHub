package com.crickethub;

import com.crickethub.dto.PlayingXiDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSquadDtos.LeadershipRequest;
import com.crickethub.dto.TeamSquadDtos.SquadMemberRequest;
import com.crickethub.dto.TeamSquadDtos.TeamStatusRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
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
import java.util.ArrayList;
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
class TeamSquadPlayingXiAndFieldingTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;

    private Team teamA;
    private Team teamB;
    private List<Player> squadA;
    private List<Player> squadB;
    private Player freeAgent;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        teamA = createTeamEntity("P43 Eagles " + ts, "P43E", "Mumbai");
        teamB = createTeamEntity("P43 Hawks " + ts, "P43H", "Delhi");

        squadA = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            squadA.add(createPlayer("P43 Eagle " + i + " " + ts, i <= 6 ? "Batsman" : "Bowler", teamA));
        }

        squadB = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            squadB.add(createPlayer("P43 Hawk " + i + " " + ts, i == 1 ? "Wicketkeeper" : "All-rounder", teamB));
        }

        freeAgent = createPlayer("P43 Free Agent " + ts, "All-rounder", null);
    }

    @Test
    @WithMockUser(roles = "PLAYER")
    void allowsAuthenticatedTeamCreationAndRejectsUnauthorizedModification() throws Exception {
        TeamRequest req = new TeamRequest(
            "Player Team " + System.nanoTime(), "PLT", null, "India", "Pune",
            null, null, null, "T20", "Club", 18, "Created by player"
        );
        mockMvc.perform(post("/api/teams")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/teams/" + teamA.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/teams/" + teamA.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/teams/" + teamA.getId()))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void managesTeamsSquadsLeadershipAndSafeArchival() throws Exception {
        // Add existing freeAgent to teamA
        mockMvc.perform(post("/api/teams/" + teamA.getId() + "/squad")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new SquadMemberRequest(freeAgent.getId(), "Bowler"))))
            .andExpect(status().isCreated());

        // Duplicate membership rejected
        mockMvc.perform(post("/api/teams/" + teamA.getId() + "/squad")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new SquadMemberRequest(freeAgent.getId(), "Bowler"))))
            .andExpect(status().isConflict());

        // Search & role filter on squad
        mockMvc.perform(get("/api/teams/" + teamA.getId() + "/squad")
                .param("search", "Free Agent")
                .param("role", "Bowler"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1));

        // Same player as captain & vice-captain rejected
        mockMvc.perform(put("/api/teams/" + teamA.getId() + "/leadership")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LeadershipRequest(squadA.get(0).getId(), squadA.get(0).getId()))))
            .andExpect(status().isBadRequest());

        // Non-squad player as captain rejected
        mockMvc.perform(put("/api/teams/" + teamA.getId() + "/leadership")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LeadershipRequest(squadB.get(0).getId(), squadA.get(1).getId()))))
            .andExpect(status().isBadRequest());

        // Valid leadership assignment
        mockMvc.perform(put("/api/teams/" + teamA.getId() + "/leadership")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LeadershipRequest(squadA.get(0).getId(), squadA.get(1).getId()))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.captainPlayerId").value(squadA.get(0).getId()))
            .andExpect(jsonPath("$.data.viceCaptainPlayerId").value(squadA.get(1).getId()));

        // Remove freeAgent from squad
        mockMvc.perform(delete("/api/teams/" + teamA.getId() + "/squad/" + freeAgent.getId()))
            .andExpect(status().isOk());

        // Create a historical match for teamA -> cannot hard delete teamA, must archive instead
        Match m = createMatch("P43 Archive Guard Match", "UPCOMING");
        mockMvc.perform(delete("/api/teams/" + teamA.getId()))
            .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/teams/" + teamA.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamStatusRequest(false))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.active").value(false));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void validatesPlayingXiSubstitutesAndLocking() throws Exception {
        Match match = createMatch("P43 Playing XI Match", "UPCOMING");

        // Wrong-team player rejected
        List<PlayingXiDto.PlayingXiPlayerInput> wrongTeamInputs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            wrongTeamInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(i).getId(), i + 1, i == 0, i == 1, false));
        }
        wrongTeamInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadB.get(0).getId(), 11, false, false, false));

        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(teamA.getId(), wrongTeamInputs))))
            .andExpect(status().isBadRequest());

        // Duplicate player rejected
        List<PlayingXiDto.PlayingXiPlayerInput> dupInputs = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            dupInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(0).getId(), i + 1, i == 0, false, false));
        }
        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(teamA.getId(), dupInputs))))
            .andExpect(status().isBadRequest());

        // Substitute designated as captain rejected
        List<PlayingXiDto.PlayingXiPlayerInput> badSubInputs = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            badSubInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(i).getId(), i + 1, false, i == 1, false));
        }
        badSubInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(11).getId(), 12, true, false, true));
        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(teamA.getId(), badSubInputs))))
            .andExpect(status().isBadRequest());

        // Valid 11 starters + 1 substitute saved
        List<PlayingXiDto.PlayingXiPlayerInput> validInputs = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            validInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(i).getId(), i + 1, i == 0, i == 1, false));
        }
        validInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squadA.get(11).getId(), 12, false, false, true));
        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(teamA.getId(), validInputs))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.players.length()").value(12))
            .andExpect(jsonPath("$.data.players[11].substitute").value(true));

        // Start match -> Playing XI locked
        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    teamA.getId(), teamB.getId(), squadA.get(0).getId(), squadA.get(1).getId(), squadB.get(1).getId()))))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(teamA.getId(), validInputs))))
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void tracksFieldingAttributionsUndoRecalculationAndHistoricalUnavailability() throws Exception {
        // 1. Historical match WITHOUT fielder attribution
        Match histMatch = createMatch("P43 Historical Match", "UPCOMING");
        long histInn = startInnings(histMatch.getId(), teamA.getId(), teamB.getId(),
            squadA.get(0).getId(), squadA.get(1).getId(), squadB.get(2).getId());
        recordBall(histInn, new RecordDeliveryRequest(0, "NONE", 0, true, "CAUGHT", squadA.get(0).getId(), squadA.get(2).getId(), null, 1, null));
        mockMvc.perform(post("/api/matches/" + histMatch.getId() + "/complete")).andExpect(status().isOk());

        // Historical match has unattributed catch -> fielding.available must be false (not silently 0)
        mockMvc.perform(get("/api/players/" + squadB.get(3).getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fielding.available").value(false));

        // 2. Attributed match: test wrong-team fielder rejection, BOWLED+fielder rejection, CAUGHT, STUMPED, RUN_OUT (2 fielders), and undo
        Match attrMatch = createMatch("P43 Fielder Attribution Match", "UPCOMING");
        long inn = startInnings(attrMatch.getId(), teamA.getId(), teamB.getId(),
            squadA.get(3).getId(), squadA.get(4).getId(), squadB.get(4).getId());

        // Wrong-team fielder (from teamA instead of fielding teamB) rejected
        mockMvc.perform(post("/api/innings/" + inn + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "CAUGHT", squadA.get(3).getId(), squadA.get(5).getId(), null, 1, null,
                    squadA.get(6).getId(), null))))
            .andExpect(status().isBadRequest());

        // Fielder on BOWLED rejected
        mockMvc.perform(post("/api/innings/" + inn + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "BOWLED", squadA.get(3).getId(), squadA.get(5).getId(), null, 1, null,
                    squadB.get(5).getId(), null))))
            .andExpect(status().isBadRequest());

        // Ball 1: CAUGHT by squadB[5], then UNDO it so it must NOT count in fielding stats!
        recordBall(inn, new RecordDeliveryRequest(
            0, "NONE", 0, true, "CAUGHT", squadA.get(3).getId(), squadA.get(5).getId(), null, 1, null,
            squadB.get(5).getId(), null));
        mockMvc.perform(post("/api/innings/" + inn + "/undo")).andExpect(status().isOk());

        // Re-record Ball 1: CAUGHT by squadB[6]
        recordBall(inn, new RecordDeliveryRequest(
            0, "NONE", 0, true, "CAUGHT", squadA.get(3).getId(), squadA.get(5).getId(), null, 1, null,
            squadB.get(6).getId(), null));

        // Ball 2: STUMPED by wicketkeeper squadB[0]
        recordBall(inn, new RecordDeliveryRequest(
            0, "NONE", 0, true, "STUMPED", squadA.get(5).getId(), squadA.get(6).getId(), null, 2, null,
            squadB.get(0).getId(), null));

        // Ball 3: RUN_OUT involving squadB[6] (primary) and squadB[7] (assist) -> NOT a bowler wicket!
        recordBall(inn, new RecordDeliveryRequest(
            0, "NONE", 0, true, "RUN_OUT", squadA.get(6).getId(), squadA.get(7).getId(), null, 3, null,
            squadB.get(6).getId(), squadB.get(7).getId()));

        mockMvc.perform(post("/api/matches/" + attrMatch.getId() + "/complete")).andExpect(status().isOk());

        // Verify squadB[6]: 1 catch, 1 run-out, 0 stumpings
        mockMvc.perform(get("/api/players/" + squadB.get(6).getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fielding.available").value(true))
            .andExpect(jsonPath("$.data.fielding.catches").value(1))
            .andExpect(jsonPath("$.data.fielding.runOuts").value(1))
            .andExpect(jsonPath("$.data.fielding.stumpings").value(0));

        // Verify squadB[7] (assist fielder on RUN_OUT): 1 run-out
        mockMvc.perform(get("/api/players/" + squadB.get(7).getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fielding.available").value(true))
            .andExpect(jsonPath("$.data.fielding.runOuts").value(1));

        // Verify squadB[0]: 1 stumping
        mockMvc.perform(get("/api/players/" + squadB.get(0).getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fielding.available").value(true))
            .andExpect(jsonPath("$.data.fielding.stumpings").value(1));

        // Verify squadB[5] whose catch was UNDONE: not credited
        mockMvc.perform(get("/api/players/" + squadB.get(5).getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fielding.available").value(false));

        // Verify bowler squadB[4] got 2 bowler wickets (CAUGHT + STUMPED), NOT 3 (RUN_OUT excluded)
        mockMvc.perform(get("/api/players/" + squadB.get(4).getId() + "/bowling-statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.wickets").value(2));
    }

    private Team createTeamEntity(String name, String shortCode, String location) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(shortCode);
        t.setLocation(location);
        t.setFormat("T20");
        t.setActive(true);
        return teamRepository.save(t);
    }

    private Player createPlayer(String name, String role, Team team) {
        Player p = new Player();
        p.setFullName(name);
        p.setPlayingRole(role);
        p.setCurrentTeam(team);
        p = playerRepository.save(p);
        if (team != null) {
            team.getSquadPlayers().add(p);
            team.getPlayers().add(p);
        }
        return p;
    }

    private Match createMatch(String title, String status) {
        Match m = new Match();
        m.setMatchTitle(title);
        m.setTeam1(teamA);
        m.setTeam2(teamB);
        m.setFormat("T20");
        m.setOvers(5);
        m.setMatchDate(LocalDate.now());
        m.setMatchTime("19:30");
        m.setVenue("Chinnaswamy");
        m.setStatus(status);
        return matchRepository.save(m);
    }

    private long startInnings(Long matchId, Long batId, Long bowlId, Long sId, Long nsId, Long bId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/matches/" + matchId + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(batId, bowlId, sId, nsId, bId))))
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

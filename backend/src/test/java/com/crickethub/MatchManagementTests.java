package com.crickethub;

import com.crickethub.entity.Match;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MatchManagementTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private MatchRepository matchRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ObjectMapper objectMapper;

    private Match adminMatch;
    private Team team1;
    private Team team2;
    private Team team3;

    @BeforeEach
    void setUp() {
        User admin = new User();
        admin.setFullName("Admin P40");
        admin.setUsername("admin_p40_" + System.nanoTime());
        admin.setEmail("admin_p40@crickethub.test");
        admin.setPasswordHash("hashed");
        admin.setAccountRole(Role.ADMIN);
        admin.setActive(true);
        admin = userRepository.save(admin);

        User player = new User();
        player.setFullName("Player P40");
        player.setUsername("player_p40_" + System.nanoTime());
        player.setEmail("player@crickethub.test");
        player.setPasswordHash("hashed");
        player.setAccountRole(Role.PLAYER);
        player.setActive(true);
        userRepository.save(player);

        team1 = new Team();
        team1.setName("P40 Strikers " + System.nanoTime());
        team1.setShortName("P4S");
        team1.setLocation("Mumbai");
        team1.setFormat("T20");
        team1 = teamRepository.save(team1);

        team2 = new Team();
        team2.setName("P40 Royals " + System.nanoTime());
        team2.setShortName("P4R");
        team2.setLocation("Jaipur");
        team2.setFormat("T20");
        team2 = teamRepository.save(team2);

        team3 = new Team();
        team3.setName("P40 Titans " + System.nanoTime());
        team3.setShortName("P4T");
        team3.setLocation("Ahmedabad");
        team3.setFormat("T20");
        team3 = teamRepository.save(team3);

        adminMatch = new Match();
        adminMatch.setMatchTitle("Admin Owned Fixture");
        adminMatch.setTeam1(team1);
        adminMatch.setTeam2(team2);
        adminMatch.setMatchDate(java.time.LocalDate.of(2027, 5, 9));
        adminMatch.setMatchTime("16:00");
        adminMatch.setVenue("Eden Gardens");
        adminMatch.setFormat("T20");
        adminMatch.setOvers(20);
        adminMatch.setStatus("UPCOMING");
        adminMatch.setCreatedBy(admin);
        adminMatch = matchRepository.save(adminMatch);
    }

    @Test
    @WithMockUser(username = "player@crickethub.test", roles = {"PLAYER"})
    void regularUserCanCreateOwnMatchAndIsForbiddenFromOthersMatches() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "team1Id", team1.getId(),
            "team2Id", team2.getId(),
            "matchDate", "2027-05-10",
            "matchTime", "19:30",
            "venue", "Wankhede",
            "format", "T20",
            "overs", 20
        ));

        MvcResult createdRes = mockMvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").isNumber())
            .andReturn();
        long ownMatchId = objectMapper.readTree(createdRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        mockMvc.perform(put("/api/matches/" + adminMatch.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/matches/" + adminMatch.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ABANDONED\"}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/matches/" + adminMatch.getId()))
            .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/matches/" + ownMatchId).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/matches/" + ownMatchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ABANDONED\",\"reason\":\"Rain\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/matches/" + ownMatchId))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin_p40@crickethub.test", roles = {"ADMIN"})
    void adminMatchLifecycleValidationConflictAndFiltering() throws Exception {
        // Same-team validation rejected (400)
        mockMvc.perform(post("/api/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "team1Id", team1.getId(),
                    "team2Id", team1.getId(),
                    "matchDate", "2027-06-01",
                    "matchTime", "18:00",
                    "venue", "Chepauk",
                    "format", "T20",
                    "overs", 20
                ))))
            .andExpect(status().isBadRequest());

        // Invalid format rejected (400)
        mockMvc.perform(post("/api/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "team1Id", team1.getId(),
                    "team2Id", team2.getId(),
                    "matchDate", "2027-06-01",
                    "matchTime", "18:00",
                    "venue", "Chepauk",
                    "format", "INVALID_FMT",
                    "overs", 20
                ))))
            .andExpect(status().isBadRequest());

        // Valid admin match creation (201)
        MvcResult createdRes = mockMvc.perform(post("/api/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "matchTitle", "City Derby",
                    "team1Id", team1.getId(),
                    "team2Id", team2.getId(),
                    "matchDate", "2027-06-01",
                    "matchTime", "18:00",
                    "venue", "Chepauk",
                    "format", "T20",
                    "overs", 20
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value("UPCOMING"))
            .andReturn();

        long matchId = objectMapper.readTree(createdRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        // Conflicting fixture for team1 at same date/time rejected (409)
        mockMvc.perform(post("/api/matches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "team1Id", team1.getId(),
                    "team2Id", team3.getId(),
                    "matchDate", "2027-06-01",
                    "matchTime", "18:00",
                    "venue", "Motera",
                    "format", "T20",
                    "overs", 20
                ))))
            .andExpect(status().isConflict());

        // Valid match update (200)
        mockMvc.perform(put("/api/matches/" + matchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "matchTitle", "City Derby Updated",
                    "team1Id", team1.getId(),
                    "team2Id", team2.getId(),
                    "matchDate", "2027-06-02",
                    "matchTime", "19:30",
                    "venue", "Wankhede",
                    "format", "ODI",
                    "overs", 50
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.format").value("ODI"));

        // Invalid status transition UPCOMING -> COMPLETED rejected (400)
        mockMvc.perform(patch("/api/matches/" + matchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}"))
            .andExpect(status().isBadRequest());

        // Filtering & pagination
        mockMvc.perform(get("/api/matches")
                .param("teamId", String.valueOf(team1.getId()))
                .param("format", "ODI")
                .param("status", "UPCOMING")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items[0].id").value(matchId));

        // Valid transition UPCOMING -> ABANDONED
        mockMvc.perform(patch("/api/matches/" + matchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ABANDONED\",\"reason\":\"Rain\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("ABANDONED"));

        // Reopening ABANDONED -> LIVE rejected (400)
        mockMvc.perform(patch("/api/matches/" + matchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LIVE\"}"))
            .andExpect(status().isBadRequest());

        // Delete ABANDONED fixture (200)
        mockMvc.perform(delete("/api/matches/" + matchId))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin_p40@crickethub.test", roles = {"ADMIN"})
    void myLiveMatchesAndPlayerOfTheMatchEndpointWork() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "team1Id", team1.getId(),
            "team2Id", team2.getId(),
            "matchDate", "2027-07-10",
            "matchTime", "19:30",
            "venue", "Chinnaswamy",
            "format", "T20",
            "overs", 20
        ));
        MvcResult createdRes = mockMvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn();
        long matchId = objectMapper.readTree(createdRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        mockMvc.perform(patch("/api/matches/" + matchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LIVE\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/matches/my-live"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[?(@.matchId == " + matchId + ")]").exists());

        mockMvc.perform(patch("/api/matches/" + matchId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/matches/" + matchId + "/player-of-the-match")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerOfTheMatch\":\"A. Verma\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.playerOfTheMatch").value("A. Verma"));

        // Invalid 4-digit year outside 2020-2100 rejected (400)
        String badDateBody = objectMapper.writeValueAsString(Map.of(
            "team1Id", team1.getId(),
            "team2Id", team2.getId(),
            "matchDate", "0026-12-22",
            "matchTime", "19:30",
            "venue", "Chinnaswamy",
            "format", "T20",
            "overs", 20
        ));
        mockMvc.perform(post("/api/matches").contentType(MediaType.APPLICATION_JSON).content(badDateBody))
            .andExpect(status().isBadRequest());
    }
}

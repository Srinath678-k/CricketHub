package com.crickethub;

import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LiveScoringEngineTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;

    @Test
    @WithMockUser(roles = "SCORER")
    void fullInningsScoringExtrasWicketsUndoAndSecondInningsTarget() throws Exception {
        long ts = System.currentTimeMillis();

        Team t1 = new Team();
        t1.setName("Scorer Alpha " + ts);
        t1.setShortCode("SCA");
        t1.setLocation("Melbourne");
        t1.setFormat("T20");
        t1 = teamRepository.save(t1);

        Team t2 = new Team();
        t2.setName("Scorer Beta " + ts);
        t2.setShortCode("SCB");
        t2.setLocation("Sydney");
        t2.setFormat("T20");
        t2 = teamRepository.save(t2);

        Player p1 = new Player(); p1.setFullName("Alpha Opener 1"); p1.setPlayingRole("Batsman"); p1 = playerRepository.save(p1);
        Player p2 = new Player(); p2.setFullName("Alpha Opener 2"); p2.setPlayingRole("Batsman"); p2 = playerRepository.save(p2);
        Player p3 = new Player(); p3.setFullName("Alpha No3"); p3.setPlayingRole("All-rounder"); p3 = playerRepository.save(p3);
        Player b1 = new Player(); b1.setFullName("Beta Bowler 1"); b1.setPlayingRole("Bowler"); b1 = playerRepository.save(b1);

        Match match = new Match();
        match.setMatchTitle("Alpha vs Beta");
        match.setTeam1(t1);
        match.setTeam2(t2);
        match.setFormat("T20");
        match.setOvers(2);
        match.setMatchDate(LocalDate.now());
        match.setMatchTime("06:00 PM");
        match.setVenue("MCG");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);

        // Start 1st innings
        StartInningsRequest start1 = new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId());
        MvcResult startRes = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(start1)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.inningsNumber").value(1))
            .andReturn();

        long innings1Id = objectMapper.readTree(startRes.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        // Ball 1: FOUR (legal -> 0.1, 4 runs)
        mockMvc.perform(post("/api/innings/" + innings1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(4))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.1"));

        // Event 2: WIDE (illegal -> still 0.1, 5 runs, wides=1)
        mockMvc.perform(post("/api/innings/" + innings1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "WIDE", 0, false, null, null, null, null, 2, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(5))
            .andExpect(jsonPath("$.data.wides").value(1))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.1"));

        // Event 3: NO_BALL + SIX (illegal -> still 0.1, 12 runs, noBalls=1)
        mockMvc.perform(post("/api/innings/" + innings1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(6, "NO_BALL", 0, false, null, null, null, null, 3, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(12))
            .andExpect(jsonPath("$.data.noBalls").value(1))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.1"));

        // Ball 2: BOWLED WICKET (legal -> 0.2, 1 wicket)
        mockMvc.perform(post("/api/innings/" + innings1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "NONE", 0, true, "BOWLED", p1.getId(), p3.getId(), null, 4, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalWickets").value(1))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.2"));

        // Undo last delivery -> reverts wicket and returns to 0.1
        mockMvc.perform(post("/api/innings/" + innings1Id + "/undo"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalWickets").value(0))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.1"));

        // Complete 1st innings (score = 12 -> target = 13)
        mockMvc.perform(post("/api/innings/" + innings1Id + "/complete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.inningsStatus").value("COMPLETED"));

        // Start 2nd innings -> verify targetRuns = 13
        StartInningsRequest start2 = new StartInningsRequest(t2.getId(), t1.getId(), b1.getId(), p2.getId(), p1.getId());
        MvcResult start2Res = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(start2)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.inningsNumber").value(2))
            .andExpect(jsonPath("$.data.targetRuns").value(13))
            .andReturn();

        long innings2Id = objectMapper.readTree(start2Res.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        // Scorecard & public live-score GET endpoints work
        mockMvc.perform(get("/api/innings/" + innings1Id + "/scorecard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(12));

        mockMvc.perform(get("/api/matches/" + match.getId() + "/live-score"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activeInningsId").value(innings2Id));
    }

    @Test
    @WithMockUser(roles = "PLAYER")
    void regularPlayerCannotRecordDelivery() throws Exception {
        mockMvc.perform(post("/api/innings/1/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(1, "NONE", 0, false, null, null, null, null, null, null))))
            .andExpect(status().isForbidden());
    }
}

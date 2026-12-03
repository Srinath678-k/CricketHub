package com.crickethub;

import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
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
class Phase13AnalyticsTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;

    @Test
    @WithMockUser(roles = "SCORER")
    void careerStatsPartnershipsOverSummaryAndUndoReflection() throws Exception {
        long ts = System.currentTimeMillis();

        Team t1 = new Team(); t1.setName("Analytics A " + ts); t1.setShortCode("ANA"); t1.setLocation("Melbourne"); t1.setFormat("T20"); t1 = teamRepository.save(t1);
        Team t2 = new Team(); t2.setName("Analytics B " + ts); t2.setShortCode("ANB"); t2.setLocation("Sydney"); t2.setFormat("T20"); t2 = teamRepository.save(t2);

        Player batter = new Player(); batter.setFullName("Stat Batter " + ts); batter.setPlayingRole("Batsman"); batter = playerRepository.save(batter);
        Player partner = new Player(); partner.setFullName("Stat Partner " + ts); partner.setPlayingRole("Batsman"); partner = playerRepository.save(partner);
        Player bowler = new Player(); bowler.setFullName("Stat Bowler " + ts); bowler.setPlayingRole("Bowler"); bowler = playerRepository.save(bowler);

        Match match = new Match();
        match.setMatchTitle("Analytics Match");
        match.setTeam1(t1);
        match.setTeam2(t2);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(LocalDate.now());
        match.setMatchTime("05:00 PM");
        match.setVenue("MCG");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);

        MvcResult startRes = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), batter.getId(), partner.getId(), bowler.getId()))))
            .andExpect(status().isCreated())
            .andReturn();

        long inningsId = objectMapper.readTree(startRes.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        // 2 balls: SIX + FOUR = 10 runs off 2 balls -> SR = 500.0
        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 2, null))))
            .andExpect(status().isOk());

        // Verify player batting & bowling endpoints
        mockMvc.perform(get("/api/players/" + batter.getId() + "/batting-statistics?format=T20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(10))
            .andExpect(jsonPath("$.data.ballsFaced").value(2))
            .andExpect(jsonPath("$.data.strikeRate").value(500.0))
            .andExpect(jsonPath("$.data.fours").value(1))
            .andExpect(jsonPath("$.data.sixes").value(1));

        mockMvc.perform(get("/api/players/" + bowler.getId() + "/bowling-statistics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.runsConceded").value(10))
            .andExpect(jsonPath("$.data.economyRate").value(30.0));

        // Verify match scorecard, partnerships, over-summary, and analysis
        mockMvc.perform(get("/api/matches/" + match.getId() + "/scorecard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.innings[0].powerplayRuns").value(10));

        mockMvc.perform(get("/api/matches/" + match.getId() + "/partnerships"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data['1'][0].runs").value(10));

        mockMvc.perform(get("/api/matches/" + match.getId() + "/over-summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data['1'][0].runsInOver").value(10));

        mockMvc.perform(get("/api/matches/" + match.getId() + "/analysis"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.innings[0].totalRuns").value(10));

        // Undo last delivery -> totalRuns becomes 6
        mockMvc.perform(post("/api/innings/" + inningsId + "/undo"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/players/" + batter.getId() + "/statistics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.totalRuns").value(6));
    }
}

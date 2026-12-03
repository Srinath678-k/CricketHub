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
class Phase14RankingsAndComparisonTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;

    @Test
    @WithMockUser(roles = "SCORER")
    void rankingsUpdateAfterMatchCompletionAndComparePlayers() throws Exception {
        long ts = System.currentTimeMillis();

        Team t1 = new Team(); t1.setName("Rank Team 1 " + ts); t1.setShortCode("RK1"); t1.setLocation("Melbourne"); t1.setFormat("T20"); t1 = teamRepository.save(t1);
        Team t2 = new Team(); t2.setName("Rank Team 2 " + ts); t2.setShortCode("RK2"); t2.setLocation("Sydney"); t2.setFormat("T20"); t2 = teamRepository.save(t2);

        Player p1 = new Player(); p1.setFullName("Rank Batter " + ts); p1.setPlayingRole("All-rounder"); p1 = playerRepository.save(p1);
        Player p2 = new Player(); p2.setFullName("Rank Partner " + ts); p2.setPlayingRole("Batsman"); p2 = playerRepository.save(p2);
        Player b1 = new Player(); b1.setFullName("Rank Bowler " + ts); b1.setPlayingRole("Bowler"); b1 = playerRepository.save(b1);

        Match match = new Match();
        match.setMatchTitle("Ranking Match");
        match.setTeam1(t1);
        match.setTeam2(t2);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(LocalDate.now());
        match.setMatchTime("06:00 PM");
        match.setVenue("MCG");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);

        MvcResult startRes = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isCreated())
            .andReturn();

        long inningsId = objectMapper.readTree(startRes.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/matches/" + match.getId() + "/complete"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/rankings/batting?format=T20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.category").value("BATTING"));

        mockMvc.perform(get("/api/rankings/bowling?format=T20&qualifiedOnly=false"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.category").value("BOWLING"));

        mockMvc.perform(get("/api/rankings/top-performers?format=T20"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/players/compare?playerIds=" + p1.getId() + "," + b1.getId() + "&format=T20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.players.length()").value(2));

        mockMvc.perform(get("/api/players/" + p1.getId() + "/ranking-history?category=BATTING&format=T20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.currentRank").isNumber());
    }
}

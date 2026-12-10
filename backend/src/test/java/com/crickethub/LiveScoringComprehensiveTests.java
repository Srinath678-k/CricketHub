package com.crickethub;

import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LiveScoringComprehensiveTests {

    @LocalServerPort private int port;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtService jwtService;

    private Team t1;
    private Team t2;
    private Team tOther;
    private Player p1;
    private Player p2;
    private Player p3;
    private Player b1;
    private Player b2;
    private Match match;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        t1 = new Team(); t1.setName("P41 Alpha " + ts); t1.setShortCode("P1A"); t1.setLocation("Mumbai"); t1.setFormat("T20"); t1 = teamRepository.save(t1);
        t2 = new Team(); t2.setName("P41 Beta " + ts); t2.setShortCode("P1B"); t2.setLocation("Delhi"); t2.setFormat("T20"); t2 = teamRepository.save(t2);
        tOther = new Team(); tOther.setName("P41 Outsider " + ts); tOther.setShortCode("P1O"); tOther.setLocation("Pune"); tOther.setFormat("T20"); tOther = teamRepository.save(tOther);

        p1 = new Player(); p1.setFullName("P41 Striker"); p1.setPlayingRole("Batsman"); p1 = playerRepository.save(p1);
        p2 = new Player(); p2.setFullName("P41 NonStriker"); p2.setPlayingRole("Batsman"); p2 = playerRepository.save(p2);
        p3 = new Player(); p3.setFullName("P41 No3"); p3.setPlayingRole("All-rounder"); p3 = playerRepository.save(p3);
        b1 = new Player(); b1.setFullName("P41 Bowler1"); b1.setPlayingRole("Bowler"); b1 = playerRepository.save(b1);
        b2 = new Player(); b2.setFullName("P41 Bowler2"); b2.setPlayingRole("Bowler"); b2 = playerRepository.save(b2);

        match = new Match();
        match.setMatchTitle("P41 Alpha vs Beta");
        match.setTeam1(t1);
        match.setTeam2(t2);
        match.setFormat("T20");
        match.setOvers(1);
        match.setMatchDate(LocalDate.now());
        match.setMatchTime("19:00");
        match.setVenue("Wankhede");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);
    }

    @Test
    @WithMockUser(roles = "SCORER")
    void validatesTeamsDismissalsStrikeRotationOverCompletionChaseAndIdempotency() throws Exception {
        // Non-participating team rejected (400)
        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), tOther.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isBadRequest());

        // Start 1st innings
        MvcResult start1Res = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isCreated())
            .andReturn();
        long inn1Id = objectMapper.readTree(start1Res.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();

        // Cannot start another innings while 1st is IN_PROGRESS
        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t2.getId(), t1.getId(), b1.getId(), b2.getId(), p1.getId()))))
            .andExpect(status().isBadRequest());

        // Ball 1: 1 run -> rotates strike to p2
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(1, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.strikerName").value("P41 NonStriker"))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.1"));

        // Duplicate sequence 1 rejected (400)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(1, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isBadRequest());

        // Invalid dismissal BOWLED on WIDE rejected (400)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "WIDE", 0, true, "BOWLED", p2.getId(), p3.getId(), null, 2, null))))
            .andExpect(status().isBadRequest());

        // Ball 2: LEG_BYE (2 runs, legal -> 0.2, total=3)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "LEG_BYE", 2, false, null, null, null, null, 2, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(3))
            .andExpect(jsonPath("$.data.legByes").value(2))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.2"));

        // Event 3: NO_BALL + RUN_OUT allowed (illegal -> still 0.2, total=4, wickets=1)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "NO_BALL", 0, true, "RUN_OUT", p2.getId(), p3.getId(), null, 3, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(4))
            .andExpect(jsonPath("$.data.totalWickets").value(1))
            .andExpect(jsonPath("$.data.oversCompleted").value("0.2"));

        // Dismissing already-out p2 rejected (400)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "NONE", 0, true, "BOWLED", p2.getId(), null, null, 4, null))))
            .andExpect(status().isBadRequest());

        // Balls 3, 4, 5, 6 -> completes 1-over innings automatically
        for (int seq = 4; seq <= 7; seq++) {
            mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null))))
                .andExpect(status().isOk());
        }

        // Cannot record delivery after innings auto-completed (400)
        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(1, "NONE", 0, false, null, null, null, null, 8, null))))
            .andExpect(status().isBadRequest());

        // Start 2nd innings (target = 5) and chase with a SIX
        MvcResult start2Res = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t2.getId(), t1.getId(), b1.getId(), b2.getId(), p1.getId()))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.targetRuns").value(5))
            .andReturn();
        long inn2Id = objectMapper.readTree(start2Res.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();

        mockMvc.perform(post("/api/innings/" + inn2Id + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.inningsStatus").value("COMPLETED"));

        // Complete match -> COMPLETED, undo rejected afterwards
        mockMvc.perform(post("/api/matches/" + match.getId() + "/complete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.matchStatus").value("COMPLETED"));

        mockMvc.perform(post("/api/innings/" + inn2Id + "/undo"))
            .andExpect(status().isBadRequest());

        // Reconstruction check via GET
        mockMvc.perform(get("/api/innings/" + inn1Id + "/scorecard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(4))
            .andExpect(jsonPath("$.data.oversCompleted").value("1.0"));
    }

    @Test
    void publishesLiveScoreWebSocketEventAfterCommit() throws Exception {
        User scorer = userRepository.findByEmailIgnoreCase("ws_scorer_41@crickethub.test").orElseGet(() -> {
            User u = new User();
            u.setFullName("WS Scorer 41");
            u.setUsername("ws_scorer_41");
            u.setEmail("ws_scorer_41@crickethub.test");
            u.setPasswordHash("hashed");
            u.setAccountRole(Role.SCORER);
            u.setActive(true);
            return userRepository.save(u);
        });
        String jwt = jwtService.generateToken(scorer);

        SockJsClient sockJsClient = new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient())));
        WebSocketStompClient stompClient = new WebSocketStompClient(sockJsClient);
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        CompletableFuture<Map> received = new CompletableFuture<>();
        StompSession session = stompClient.connectAsync(
            "ws://localhost:" + port + "/ws",
            new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session.subscribe("/topic/matches/" + match.getId() + "/live-score", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.complete((Map) payload);
            }
        });
        Thread.sleep(200);

        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .header("Authorization", "Bearer " + jwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isCreated());

        Map wsPayload = received.get(5, TimeUnit.SECONDS);
        assertNotNull(wsPayload);
        assertEquals("LIVE", wsPayload.get("matchStatus"));

        session.disconnect();
        stompClient.stop();
    }
}

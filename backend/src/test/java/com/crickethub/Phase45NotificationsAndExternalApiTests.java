package com.crickethub;

import com.crickethub.dto.ExternalCricketDto.ExternalFeedResponse;
import com.crickethub.dto.ExternalCricketDto.ExternalMatchDto;
import com.crickethub.dto.NotificationSummaryDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.crickethub.service.ExternalCricketApiService;
import com.crickethub.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class Phase45NotificationsAndExternalApiTests {

    @LocalServerPort private int port;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private TournamentRepository tournamentRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private JwtService jwtService;

    private User userA;
    private User userB;
    private User scorer;
    private String jwtA;
    private String jwtB;
    private String jwtScorer;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        userA = createUser("p45_a_" + ts + "@crickethub.test", "p45a_" + ts, Role.PLAYER);
        userB = createUser("p45_b_" + ts + "@crickethub.test", "p45b_" + ts, Role.PLAYER);
        scorer = createUser("p45_sc_" + ts + "@crickethub.test", "p45sc_" + ts, Role.SCORER);
        jwtA = jwtService.generateToken(userA);
        jwtB = jwtService.generateToken(userB);
        jwtScorer = jwtService.generateToken(scorer);
    }

    @Test
    void enforcesNotificationIsolationDeduplicationReadDeleteAndScoringEvents() throws Exception {
        // 1. Direct notification creation + duplicate eventKey prevention
        NotificationSummaryDto n1 = notificationService.notifyUserIfAllowed(
            userA, NotificationType.TEAM_UPDATE, "Squad Update", "Lineup announced", "/teams/1",
            null, 1L, null, "TEAM_UPD_45_" + userA.getId()
        );
        assertNotNull(n1);
        NotificationSummaryDto duplicate = notificationService.notifyUserIfAllowed(
            userA, NotificationType.TEAM_UPDATE, "Squad Update", "Lineup announced", "/teams/1",
            null, 1L, null, "TEAM_UPD_45_" + userA.getId()
        );
        assertNull(duplicate);

        // User A sees notification; User B does NOT (isolation)
        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + jwtA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + jwtB))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(0));

        // User B cannot mark or delete User A's notification (403)
        mockMvc.perform(patch("/api/notifications/" + n1.id() + "/read")
                .header("Authorization", "Bearer " + jwtB))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/notifications/" + n1.id())
                .header("Authorization", "Bearer " + jwtB))
            .andExpect(status().isForbidden());

        // User A marks as read and deletes
        mockMvc.perform(patch("/api/notifications/" + n1.id() + "/read")
                .header("Authorization", "Bearer " + jwtA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(get("/api/notifications/unread-count").header("Authorization", "Bearer " + jwtA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.unreadCount").value(0));

        mockMvc.perform(delete("/api/notifications/" + n1.id())
                .header("Authorization", "Bearer " + jwtA))
            .andExpect(status().isOk());

        // 2. Live scoring events generate FOUR, SIX, OVER_COMPLETED notifications
        long ts = System.nanoTime();
        Team t1 = createTeam("P45 Team1 " + ts, "P45A");
        Team t2 = createTeam("P45 Team2 " + ts, "P45B");
        Player p1 = createPlayer("P45 Striker " + ts, t1);
        Player p2 = createPlayer("P45 NonStriker " + ts, t1);
        Player b1 = createPlayer("P45 Bowler " + ts, t2);
        Match m = createMatch("P45 Event Match", t1, t2, null);

        MvcResult startRes = mockMvc.perform(post("/api/matches/" + m.getId() + "/innings/start")
                .header("Authorization", "Bearer " + jwtScorer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isCreated())
            .andReturn();
        long innId = objectMapper.readTree(startRes.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();

        // Ball 1: FOUR, Ball 2: SIX, Balls 3..6: 0 runs -> completes Over 1
        recordBall(innId, new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, null));
        recordBall(innId, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 2, null));
        for (int seq = 3; seq <= 6; seq++) {
            recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }

        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + jwtA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[*].category", hasItem("FOUR")))
            .andExpect(jsonPath("$.data[*].category", hasItem("SIX")))
            .andExpect(jsonPath("$.data[*].category", hasItem("OVER_COMPLETED")));
    }

    @Test
    void enforcesWebSocketPrivateSubscriptionAuthAndDeliversUserNotification() throws Exception {
        SockJsClient sockJsClient = new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient())));
        WebSocketStompClient stompClient = new WebSocketStompClient(sockJsClient);
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        // 1. Unauthenticated connection subscribing to /user/queue/notifications must be rejected
        CompletableFuture<Throwable> errorFuture = new CompletableFuture<>();
        StompSession unauthSession = stompClient.connectAsync(
            "ws://localhost:" + port + "/ws",
            new StompSessionHandlerAdapter() {
                @Override
                public void handleTransportError(StompSession session, Throwable exception) {
                    errorFuture.complete(exception);
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {}
            }
        ).get(5, TimeUnit.SECONDS);
        unauthSession.subscribe("/user/queue/notifications", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders headers) { return Map.class; }
            @Override public void handleFrame(StompHeaders headers, Object payload) {}
        });
        assertNotNull(errorFuture.get(5, TimeUnit.SECONDS));

        // 2. Authenticated connection receives private notification over /user/queue/notifications
        CompletableFuture<Map> notifFuture = new CompletableFuture<>();
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + jwtA);
        StompSession authSession = stompClient.connectAsync(
            "ws://localhost:" + port + "/ws",
            new WebSocketHttpHeaders(),
            connectHeaders,
            new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        authSession.subscribe("/user/queue/notifications", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders headers) { return Map.class; }
            @Override public void handleFrame(StompHeaders headers, Object payload) { notifFuture.complete((Map) payload); }
        });
        Thread.sleep(200);

        notificationService.notifyUserIfAllowed(
            userA, NotificationType.MATCH_STARTED, "WS Private Alert", "Test private alert",
            "/matches/1/live", 1L, null, null, "WS_PRIV_" + System.nanoTime()
        );

        Map wsNotif = notifFuture.get(5, TimeUnit.SECONDS);
        assertNotNull(wsNotif);
        assertEquals("WS Private Alert", wsNotif.get("title"));

        authSession.disconnect();
        stompClient.stop();
    }

    @Test
    void mapsExternalApiCachesHandlesRateLimitAndIsolatesInternalScoringAndStats() throws Exception {
        // 1. Spin up mock HTTP server simulating CricAPI responses, then 429 rate-limit
        AtomicInteger callCount = new AtomicInteger(0);
        AtomicInteger statusCode = new AtomicInteger(200);
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/matches", exchange -> {
            callCount.incrementAndGet();
            int code = statusCode.get();
            byte[] body = (code == 200)
                ? """
                  {
                    "status": "success",
                    "data": [
                      {
                        "id": "ext-match-1",
                        "name": "India vs Australia",
                        "matchType": "odi",
                        "status": "Live",
                        "venue": "MCG",
                        "date": "2026-12-07",
                        "teams": ["India", "Australia"],
                        "score": [{"r": 250, "w": 4, "o": 42.3, "inning": "India Innings"}],
                        "series_id": "ext-series-1",
                        "matchStarted": true,
                        "matchEnded": false
                      }
                    ]
                  }
                  """.getBytes(StandardCharsets.UTF_8)
                : "{\"status\":\"failure\",\"reason\":\"Rate limit\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        try {
            int mockPort = server.getAddress().getPort();
            ExternalCricketApiService extService = new ExternalCricketApiService(
                "http://localhost:" + mockPort, "test-api-key", 60
            );

            // First call fetches and caches
            ExternalFeedResponse<ExternalMatchDto> first = extService.getMatches();
            assertTrue(first.configured());
            assertEquals(1, first.items().size());
            assertEquals("India vs Australia", first.items().get(0).name());
            assertEquals(1, callCount.get());

            // Second call hits cache (no extra HTTP request)
            ExternalFeedResponse<ExternalMatchDto> second = extService.getMatches();
            assertEquals(1, second.items().size());
            assertEquals(1, callCount.get());

            // Simulate 429 rate limit on fresh key
            extService.clearCache();
            statusCode.set(429);
            ExternalFeedResponse<ExternalMatchDto> rateLimited = extService.getMatches();
            assertNotNull(rateLimited.message());
            assertEquals(0, rateLimited.items().size());
        } finally {
            server.stop(0);
        }

        // 2. Failure Isolation: External endpoints fail/unconfigured, yet internal scoring, standings & player stats work cleanly!
        mockMvc.perform(get("/api/external/matches/upcoming"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.configured").value(false));

        long ts = System.nanoTime();
        Team t1 = createTeam("P45 Iso A " + ts, "IA");
        Team t2 = createTeam("P45 Iso B " + ts, "IB");
        Player p1 = createPlayer("P45 Iso Batter " + ts, t1);
        Player p2 = createPlayer("P45 Iso NonStriker " + ts, t1);
        Player b1 = createPlayer("P45 Iso Bowler " + ts, t2);
        Tournament tourney = new Tournament();
        tourney.setName("P45 Iso Cup " + ts);
        tourney.setFormat("T20");
        tourney.setSeason("2026");
        tourney.setLocation("Mumbai");
        tourney.setTournamentType("LEAGUE");
        tourney.setOrganizerName("CricketHub");
        tourney.setRegistrationDeadline(LocalDate.now());
        tourney.setStartDate(LocalDate.now());
        tourney.setEndDate(LocalDate.now().plusDays(10));
        tourney.getTeams().add(t1);
        tourney.getTeams().add(t2);
        tourney = tournamentRepository.save(tourney);

        Match internalMatch = createMatch("P45 Internal Match", t1, t2, tourney);
        long matchesCountBefore = matchRepository.count();

        MvcResult startRes = mockMvc.perform(post("/api/matches/" + internalMatch.getId() + "/innings/start")
                .header("Authorization", "Bearer " + jwtScorer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(t1.getId(), t2.getId(), p1.getId(), p2.getId(), b1.getId()))))
            .andExpect(status().isCreated())
            .andReturn();
        long innId = objectMapper.readTree(startRes.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();

        recordBall(innId, new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null));
        mockMvc.perform(post("/api/matches/" + internalMatch.getId() + "/complete")
                .header("Authorization", "Bearer " + jwtScorer))
            .andExpect(status().isOk());

        // External matches never enter Match table, tournament standings, or player career stats
        assertEquals(matchesCountBefore, matchRepository.count());
        mockMvc.perform(get("/api/players/" + p1.getId() + "/statistics").param("completedOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.batting.totalRuns").value(6));
        mockMvc.perform(get("/api/tournaments/" + tourney.getId() + "/points-table"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.standings.length()").value(2));
    }

    private User createUser(String email, String username, Role role) {
        User u = new User();
        u.setFullName(username);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash("hashed");
        u.setAccountRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Team createTeam(String name, String shortCode) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(shortCode);
        t.setLocation("Mumbai");
        t.setFormat("T20");
        t.setActive(true);
        return teamRepository.save(t);
    }

    private Player createPlayer(String name, Team team) {
        Player p = new Player();
        p.setFullName(name);
        p.setPlayingRole("Batsman");
        p.setCurrentTeam(team);
        return playerRepository.save(p);
    }

    private Match createMatch(String title, Team t1, Team t2, Tournament t) {
        Match m = new Match();
        m.setMatchTitle(title);
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setTournament(t);
        m.setFormat("T20");
        m.setOvers(2);
        m.setMatchDate(LocalDate.now());
        m.setMatchTime("19:30");
        m.setVenue("Wankhede");
        m.setStatus("UPCOMING");
        return matchRepository.save(m);
    }

    private void recordBall(Long inningsId, RecordDeliveryRequest req) throws Exception {
        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .header("Authorization", "Bearer " + jwtScorer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }
}

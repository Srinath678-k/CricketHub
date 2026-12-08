package com.crickethub;

import com.crickethub.config.ProductionConfigValidator;
import com.crickethub.dto.NotificationSummaryDto;
import com.crickethub.dto.PlayingXiDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PrePhase47ScoringAndIdempotencyTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private NotificationService notificationService;

    private Team team1;
    private Team team2;
    private List<Player> squad1;
    private List<Player> squad2;
    private Player outsider;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        team1 = createTeam("Pre47 Team1 " + ts, "P47A");
        team2 = createTeam("Pre47 Team2 " + ts, "P47B");

        squad1 = new ArrayList<>();
        squad2 = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            squad1.add(createPlayer("P47 Bat " + i + " " + ts, team1));
            squad2.add(createPlayer("P47 Bowl " + i + " " + ts, team2));
        }
        outsider = createPlayer("P47 Outsider " + ts, null);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void enforcesBatterBowlerRetiredHurtPlayingXiAndMaxOversRules() throws Exception {
        Match match = createMatch("Pre47 T10 Rules Match", "T10", 6);

        // Configure Playing XI for team2 (indices 0..10 in XI; index 11 is substitute)
        List<PlayingXiDto.PlayingXiPlayerInput> xiInputs = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            xiInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squad2.get(i).getId(), i + 1, i == 0, i == 1, false));
        }
        xiInputs.add(new PlayingXiDto.PlayingXiPlayerInput(squad2.get(11).getId(), 12, false, false, true));
        mockMvc.perform(put("/api/matches/" + match.getId() + "/playing-xi")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new PlayingXiDto.SetPlayingXiRequest(team2.getId(), xiInputs))))
            .andExpect(status().isOk());

        // Wrong-team striker rejected on startInnings
        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    team1.getId(), team2.getId(), squad2.get(0).getId(), squad1.get(1).getId(), squad2.get(2).getId()))))
            .andExpect(status().isBadRequest());

        // Substitute bowler (not in Playing XI starters) rejected
        mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    team1.getId(), team2.getId(), squad1.get(0).getId(), squad1.get(1).getId(), squad2.get(11).getId()))))
            .andExpect(status().isBadRequest());

        // Valid startInnings with bowler squad2[2]
        MvcResult startRes = mockMvc.perform(post("/api/matches/" + match.getId() + "/innings/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    team1.getId(), team2.getId(), squad1.get(0).getId(), squad1.get(1).getId(), squad2.get(2).getId()))))
            .andExpect(status().isCreated())
            .andReturn();
        long innId = objectMapper.readTree(startRes.getResponse().getContentAsString()).path("data").path("activeInningsId").asLong();

        // Dismissing non-active batter (squad1[5]) rejected
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "BOWLED", squad1.get(5).getId(), squad1.get(2).getId(), null, 1, null))))
            .andExpect(status().isBadRequest());

        // RETIRED_HURT does NOT increment totalWickets (remains 0) and replaces striker with squad1[2]
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "RETIRED_HURT", squad1.get(0).getId(), squad1.get(2).getId(), null, 1, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalWickets").value(0))
            .andExpect(jsonPath("$.data.strikerName").value(squad1.get(2).getFullName()));

        // Bowl out squad1[2] -> totalWickets becomes 1, replaced by squad1[3]
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "BOWLED", squad1.get(2).getId(), squad1.get(3).getId(), null, 2, null))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalWickets").value(1));

        // Next batter already dismissed (squad1[2]) rejected
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "BOWLED", squad1.get(3).getId(), squad1.get(2).getId(), null, 3, null))))
            .andExpect(status().isBadRequest());

        // Outsider next batter rejected
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, true, "BOWLED", squad1.get(3).getId(), outsider.getId(), null, 3, null))))
            .andExpect(status().isBadRequest());

        // Balls 3, 4, 5
        for (int seq = 3; seq <= 5; seq++) {
            recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }

        // Ball 6 completes Over 1: consecutive same bowler (squad2[2]) rejected!
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, false, null, null, null, squad2.get(2).getId(), 6, null))))
            .andExpect(status().isBadRequest());

        // Ball 6 with valid nextBowler squad2[3] succeeds
        recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, squad2.get(3).getId(), 6, null));

        // Complete Overs 2, 3, 4 alternating squad2[3] and squad2[2] so squad2[2] reaches 2 overs (T10 max!)
        for (int seq = 7; seq <= 11; seq++) {
            recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }
        recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, squad2.get(2).getId(), 12, null)); // Over 2 done -> back to squad2[2]

        for (int seq = 13; seq <= 17; seq++) {
            recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }
        recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, squad2.get(3).getId(), 18, null)); // Over 3 done (squad2[2] now has 2 overs) -> squad2[3]

        for (int seq = 19; seq <= 23; seq++) {
            recordBall(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }
        // Over 4 done: trying to bring back squad2[2] who already bowled T10 max 2 overs must be rejected!
        mockMvc.perform(post("/api/innings/" + innId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(
                    0, "NONE", 0, false, null, null, null, squad2.get(2).getId(), 24, null))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void preventsDuplicateNotificationsUnderConcurrentExecution() throws Exception {
        long ts = System.nanoTime();
        User u = new User();
        u.setFullName("Concurrent User");
        u.setUsername("conc_" + ts);
        u.setEmail("conc_" + ts + "@crickethub.test");
        u.setPasswordHash("hashed");
        u.setAccountRole(Role.PLAYER);
        u.setActive(true);
        u = userRepository.save(u);

        String sharedKey = "CONC_EVENT_" + ts;
        User finalUser = u;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<NotificationSummaryDto> task = () -> {
            latch.await();
            return notificationService.notifyUserIfAllowed(
                finalUser, NotificationType.MATCH_STARTED, "Concurrent Match",
                "Started", "/matches/1/live", 1L, null, null, sharedKey
            );
        };
        Future<NotificationSummaryDto> f1 = pool.submit(task);
        Future<NotificationSummaryDto> f2 = pool.submit(task);
        latch.countDown();
        f1.get();
        f2.get();
        pool.shutdown();

        long count = notificationRepository.findByUserIdOrderByCreatedAtDesc(u.getId()).stream()
            .filter(n -> sharedKey.equals(n.getEventKey()))
            .count();
        assertEquals(1L, count);
    }

    @Test
    void validatesProductionConfigRejectsInsecureDefaults() {
        ProductionConfigValidator validator = new ProductionConfigValidator();
        ReflectionTestUtils.setField(validator, "jwtSecret", "short");
        ReflectionTestUtils.setField(validator, "dbPassword", "secret");
        ReflectionTestUtils.setField(validator, "otpDevMode", false);
        ReflectionTestUtils.setField(validator, "cookieSecure", true);
        ReflectionTestUtils.setField(validator, "demoDataEnabled", false);
        ReflectionTestUtils.setField(validator, "corsAllowedOrigins", "https://srinath678-k.github.io");
        assertThrows(IllegalStateException.class, validator::validateProductionConfig);

        ReflectionTestUtils.setField(validator, "jwtSecret", "VeryStrongUniqueProductionJwtSecretKey2026!!");
        validator.validateProductionConfig();
    }

    private Team createTeam(String name, String code) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(code);
        t.setLocation("Mumbai");
        t.setFormat("T10");
        t.setActive(true);
        return teamRepository.save(t);
    }

    private Player createPlayer(String name, Team team) {
        Player p = new Player();
        p.setFullName(name);
        p.setPlayingRole("All-rounder");
        p.setCurrentTeam(team);
        p = playerRepository.save(p);
        if (team != null) {
            team.getSquadPlayers().add(p);
            team.getPlayers().add(p);
        }
        return p;
    }

    private Match createMatch(String title, String format, int overs) {
        Match m = new Match();
        m.setMatchTitle(title);
        m.setTeam1(team1);
        m.setTeam2(team2);
        m.setFormat(format);
        m.setOvers(overs);
        m.setMatchDate(LocalDate.now());
        m.setMatchTime("19:30");
        m.setVenue("Wankhede");
        m.setStatus("UPCOMING");
        return matchRepository.save(m);
    }

    private void recordBall(Long inningsId, RecordDeliveryRequest req) throws Exception {
        mockMvc.perform(post("/api/innings/" + inningsId + "/deliveries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }
}

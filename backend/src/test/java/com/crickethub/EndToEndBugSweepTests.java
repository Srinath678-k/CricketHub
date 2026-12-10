package com.crickethub;

import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.RegisterRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSquadDtos.SquadMemberRequest;
import com.crickethub.dto.TournamentManagementDtos.TeamRegistrationRequest;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EndToEndBugSweepTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void fullFlowRegisterLoginTeamPlayersMatchScoringCompleteScorecardAndStandings() throws Exception {
        long ts = System.nanoTime();
        String userEmail = "e2e_user_" + ts + "@crickethub.test";
        String userPassword = "Password@123";

        // 1. Register user A
        RegisterRequest reg = new RegisterRequest(
            "E2E User",
            "e2e_user_" + ts,
            userEmail,
            null,
            userPassword,
            userPassword
        );
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true));

        // 2. Login as user A
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(userEmail, userPassword))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isString())
            .andReturn();
        String userJwt = objectMapper.readTree(loginRes.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();

        // 3. Create two teams as authenticated user A (creator becomes captain)
        long team1Id = createTeamWithJwt(userJwt, "E2E Falcons " + ts, "E2F");
        long team2Id = createTeamWithJwt(userJwt, "E2E Hawks " + ts, "E2H");

        // 4. Add players to both teams via squad API as team captain (user A)
        List<Long> t1Players = new ArrayList<>();
        List<Long> t2Players = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Player p1 = createPlayer("Falcons Player " + i + " " + ts, i == 3 ? "Bowler" : "Batter");
            mockMvc.perform(post("/api/teams/" + team1Id + "/squad")
                    .header("Authorization", "Bearer " + userJwt)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new SquadMemberRequest(p1.getId(), i == 3 ? "Bowler" : "Batter"))))
                .andExpect(status().isCreated());
            t1Players.add(p1.getId());

            Player p2 = createPlayer("Hawks Player " + i + " " + ts, i == 3 ? "Bowler" : "Batter");
            mockMvc.perform(post("/api/teams/" + team2Id + "/squad")
                    .header("Authorization", "Bearer " + userJwt)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new SquadMemberRequest(p2.getId(), i == 3 ? "Bowler" : "Batter"))))
                .andExpect(status().isCreated());
            t2Players.add(p2.getId());
        }

        // Admin creates tournament and approves both teams
        String adminJwt = createAdminAndLogin("e2e_admin_" + ts + "@crickethub.test");
        TournamentRequest tReq = new TournamentRequest(
            "E2E Cup " + ts, "E2E", null, "2027", "CricketHub", "Mumbai",
            LocalDate.of(2027, 8, 1), LocalDate.of(2027, 8, 20), LocalDate.of(2027, 7, 25),
            "T20", "LEAGUE_KNOCKOUT", 4, "UPCOMING",
            "Free", "e2e_admin@crickethub.test", "E2E Tournament", null,
            "Wankhede", "Standard T20", 2, 1, 1, 0, 4, "NRR_THEN_WINS", true
        );
        MvcResult tourRes = mockMvc.perform(post("/api/tournaments")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tReq)))
            .andExpect(status().isCreated())
            .andReturn();
        long tournamentId = objectMapper.readTree(tourRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        mockMvc.perform(post("/api/tournaments/" + tournamentId + "/teams/register")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(team1Id))))
            .andExpect(status().isCreated());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/tournaments/" + tournamentId + "/teams/" + team1Id + "/status")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/tournaments/" + tournamentId + "/teams/register")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRegistrationRequest(team2Id))))
            .andExpect(status().isCreated());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/tournaments/" + tournamentId + "/teams/" + team2Id + "/status")
                .header("Authorization", "Bearer " + adminJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPROVED\"}"))
            .andExpect(status().isOk());

        // 5. Create match as user A
        MvcResult matchRes = mockMvc.perform(post("/api/matches")
                .header("Authorization", "Bearer " + userJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "team1Id", team1Id,
                    "team2Id", team2Id,
                    "tournamentId", tournamentId,
                    "matchDate", "2027-08-05",
                    "matchTime", "19:00",
                    "venue", "Wankhede",
                    "format", "T20",
                    "overs", 20
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long matchId = objectMapper.readTree(matchRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        // 6. Score 1st innings
        MvcResult inn1Res = mockMvc.perform(post("/api/matches/" + matchId + "/innings/start")
                .header("Authorization", "Bearer " + userJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    team1Id, team2Id, t1Players.get(0), t1Players.get(1), t2Players.get(2)
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long inn1Id = objectMapper.readTree(inn1Res.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        mockMvc.perform(post("/api/innings/" + inn1Id + "/deliveries")
                .header("Authorization", "Bearer " + userJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, "Four"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalRuns").value(4));

        mockMvc.perform(post("/api/innings/" + inn1Id + "/complete")
                .header("Authorization", "Bearer " + userJwt))
            .andExpect(status().isOk());

        // Start 2nd innings and chase target (5+ runs)
        MvcResult inn2Res = mockMvc.perform(post("/api/matches/" + matchId + "/innings/start")
                .header("Authorization", "Bearer " + userJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StartInningsRequest(
                    team2Id, team1Id, t2Players.get(0), t2Players.get(1), t1Players.get(2)
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long inn2Id = objectMapper.readTree(inn2Res.getResponse().getContentAsString())
            .path("data").path("activeInningsId").asLong();

        mockMvc.perform(post("/api/innings/" + inn2Id + "/deliveries")
                .header("Authorization", "Bearer " + userJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, "Six to win"))))
            .andExpect(status().isOk());

        // 7. Complete match
        mockMvc.perform(post("/api/matches/" + matchId + "/complete")
                .header("Authorization", "Bearer " + userJwt))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.matchStatus").value("COMPLETED"));

        // 8. View scorecard and points table
        mockMvc.perform(get("/api/matches/" + matchId + "/scorecard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.innings.length()").value(2));

        mockMvc.perform(get("/api/tournaments/" + tournamentId + "/standings"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.standings[0].teamId").value(team2Id))
            .andExpect(jsonPath("$.data.standings[0].points").value(2));
    }

    @Test
    void validatesMissingParamsTypeMismatch404AndCrossUserAuthorization() throws Exception {
        long ts = System.nanoTime();
        String ownerJwt = createPlayerAndLogin("owner_" + ts + "@crickethub.test");
        String otherJwt = createPlayerAndLogin("other_" + ts + "@crickethub.test");
        String thirdJwt = createPlayerAndLogin("third_" + ts + "@crickethub.test");

        long ownerTeamId = createTeamWithJwt(ownerJwt, "Owner Team " + ts, "OWN");
        long otherTeamId = createTeamWithJwt(otherJwt, "Other Team " + ts, "OTH");

        MvcResult matchRes = mockMvc.perform(post("/api/matches")
                .header("Authorization", "Bearer " + ownerJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "team1Id", ownerTeamId,
                    "team2Id", otherTeamId,
                    "matchDate", "2027-09-01",
                    "matchTime", "18:00",
                    "venue", "Eden",
                    "format", "T20",
                    "overs", 20
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long ownerMatchId = objectMapper.readTree(matchRes.getResponse().getContentAsString())
            .path("data").path("id").asLong();

        // Cross-user edit/delete attempts must be rejected (403)
        mockMvc.perform(put("/api/teams/" + ownerTeamId)
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRequest(
                    "Hijacked", "HJK", null, "India", "Pune", null, null, null, "T20", "Club", 18, null
                ))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(delete("/api/teams/" + ownerTeamId)
                .header("Authorization", "Bearer " + otherJwt))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(delete("/api/matches/" + ownerMatchId)
                .header("Authorization", "Bearer " + thirdJwt))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.success").value(false));

        // Player cannot self-assign currentTeamId via PUT /api/players/me without captain approval
        mockMvc.perform(put("/api/players/me")
                .header("Authorization", "Bearer " + otherJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Self Assign Attempt",
                    "playingRole", "Batter",
                    "currentTeamId", ownerTeamId
                ))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.success").value(false));

        // 404 returns standard ApiResponse
        mockMvc.perform(get("/api/matches/9999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/teams/9999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false));

        // 400 on type mismatch & missing request parameter returns standard ApiResponse (not 500)
        mockMvc.perform(get("/api/matches/not-a-number"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/players/compare"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    private long createTeamWithJwt(String jwt, String name, String shortName) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + jwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new TeamRequest(
                    name, shortName, null, "India", "Mumbai", null, null, null, "T20", "Club", 18, "Test team"
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("id").asLong();
    }

    private Player createPlayer(String name, String role) {
        Player p = new Player();
        p.setFullName(name);
        p.setPlayingRole(role);
        p.setBattingStyle("Right-hand bat");
        p.setBowlingStyle("Right-arm medium");
        return playerRepository.save(p);
    }

    private String createPlayerAndLogin(String email) throws Exception {
        User u = new User();
        u.setFullName("Test User");
        u.setUsername("user_" + System.nanoTime());
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password@123"));
        u.setAccountRole(Role.PLAYER);
        u.setActive(true);
        userRepository.save(u);
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, "Password@123"))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    private String createAdminAndLogin(String email) throws Exception {
        User u = new User();
        u.setFullName("Admin User");
        u.setUsername("admin_" + System.nanoTime());
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password@123"));
        u.setAccountRole(Role.ADMIN);
        u.setActive(true);
        userRepository.save(u);
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, "Password@123"))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}

package com.crickethub;

import com.crickethub.dto.ChangePasswordRequest;
import com.crickethub.dto.UpdateUserProfileRequest;
import com.crickethub.dto.UserActivityDto;
import com.crickethub.dto.UserPreferenceDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.FollowService;
import com.crickethub.service.UserActivityService;
import com.crickethub.service.UserDashboardService;
import com.crickethub.service.UserPreferenceService;
import com.crickethub.service.UserProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfilesAndPersonalizationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private TournamentRepository tournamentRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UserProfileService profileService;
    @Autowired private FollowService followService;
    @Autowired private UserDashboardService dashboardService;
    @Autowired private UserActivityService activityService;
    @Autowired private UserPreferenceService preferenceService;

    private User user;
    private Team team;
    private Team opponent;
    private Player player;
    private Tournament tournament;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setFullName("Profile Test User");
        user.setUsername("profileuser");
        user.setEmail("profile_test@crickethub.test");
        user.setPasswordHash(passwordEncoder.encode("SecretPass1!"));
        user = userRepository.save(user);

        team = new Team();
        team.setName("Royals XI");
        team.setShortName("ROY");
        team.setCity("Jaipur");
        team.setFormat("T20");
        team = teamRepository.save(team);

        opponent = new Team();
        opponent.setName("Titans XI");
        opponent.setShortName("TIT");
        opponent.setCity("Ahmedabad");
        opponent.setFormat("T20");
        opponent = teamRepository.save(opponent);

        player = new Player();
        player.setFullName("Sanju Samson");
        player.setNationality("India");
        player.setPlayingRole("Wicketkeeper");
        player.setCurrentTeam(team);
        player = playerRepository.save(player);

        tournament = new Tournament();
        tournament.setName("Premier T20 Cup");
        tournament.setOrganizerName("CricketHub");
        tournament.setLocation("India");
        tournament.setStartDate(LocalDate.now());
        tournament.setEndDate(LocalDate.now().plusDays(14));
        tournament.setRegistrationDeadline(LocalDate.now().plusDays(1));
        tournament.setFormat("T20");
        tournament.setTournamentType("League");
        tournament.setStatus("Upcoming");
        tournament = tournamentRepository.save(tournament);

        Match upcoming = new Match();
        upcoming.setMatchTitle("Royals XI vs Titans XI");
        upcoming.setTeam1(team);
        upcoming.setTeam2(opponent);
        upcoming.setTournament(tournament);
        upcoming.setFormat("T20");
        upcoming.setOvers(20);
        upcoming.setMatchDate(LocalDate.now().plusDays(2));
        upcoming.setMatchTime("19:30");
        upcoming.setVenue("Jaipur Stadium");
        upcoming.setStatus("UPCOMING");
        matchRepository.save(upcoming);
    }

    @Test
    void testProfileViewUpdateUploadAndChangePassword() {
        var loaded = profileService.getProfile(user.getId());
        assertEquals("profile_test@crickethub.test", loaded.email());

        var updated = profileService.updateProfile(
            user.getId(),
            new UpdateUserProfileRequest("Updated Name", "profileuser_new", LocalDate.of(1998, 5, 10), "India", "ODI", "Cricket fan")
        );
        assertEquals("Updated Name", updated.fullName());
        assertEquals("profile_test@crickethub.test", updated.email());
        assertEquals("PLAYER", updated.accountRole());

        // Valid PNG magic bytes
        byte[] pngBytes = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile validPng = new MockMultipartFile("file", "avatar.png", "image/png", pngBytes);
        var withAvatar = profileService.uploadProfilePicture(user.getId(), validPng);
        assertNotNull(withAvatar.profilePictureUrl());
        assertTrue(withAvatar.profilePictureUrl().startsWith("/uploads/profiles/"));

        // Reject executable / invalid file
        MockMultipartFile exeFile = new MockMultipartFile("file", "evil.exe", "application/octet-stream", "MZ".getBytes());
        assertThrows(IllegalArgumentException.class, () -> profileService.uploadProfilePicture(user.getId(), exeFile));

        // Change password
        profileService.changePassword(user.getId(), new ChangePasswordRequest("SecretPass1!", "NewSecretPass2!", "NewSecretPass2!"));
        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        assertTrue(passwordEncoder.matches("NewSecretPass2!", reloaded.getPasswordHash()));
    }

    @Test
    void testFollowDashboardFeedActivityAndPreferences() {
        followService.followTeam(user.getId(), team.getId());
        followService.followPlayer(user.getId(), player.getId());
        var following = followService.followTournament(user.getId(), tournament.getId());
        assertEquals(1, following.teams().size());
        assertEquals(1, following.players().size());
        assertEquals(1, following.tournaments().size());

        var dashboard = dashboardService.getDashboard(user.getId());
        assertEquals(1, dashboard.favoriteTeams().size());
        assertEquals(1, dashboard.upcomingFavoriteMatches().size());

        var feed = dashboardService.getFeed(user.getId(), "UPCOMING");
        assertEquals(1, feed.upcomingMatches().size());

        activityService.recordActivity(user.getId(), new UserActivityDto.RecordActivityRequest("PLAYER", player.getId(), player.getFullName(), "/players/" + player.getId()));
        assertEquals(1, activityService.getRecentActivity(user.getId()).size());
        activityService.clearActivity(user.getId());
        assertEquals(0, activityService.getRecentActivity(user.getId()).size());

        var savedPrefs = preferenceService.updatePreferences(user.getId(), new UserPreferenceDto("ODI", tournament.getId(), "India", "COMPACT", "LIGHT"));
        assertEquals("ODI", savedPrefs.preferredFormat());
        assertEquals("COMPACT", savedPrefs.dashboardLayout());

        followService.unfollowTournament(user.getId(), tournament.getId());
        assertEquals(0, followService.getFollowing(user.getId()).tournaments().size());
    }

    @Test
    void testUnauthorizedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/feed")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/preferences")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/activity")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "profile_test@crickethub.test", roles = "PLAYER")
    void testAuthenticatedProfileEndpointsReturn200() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/feed")).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/preferences")).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/activity")).andExpect(status().isOk());
    }
}

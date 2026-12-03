package com.crickethub;

import com.crickethub.dto.NotificationPreferenceDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Notification;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.FollowService;
import com.crickethub.service.LiveScoringService;
import com.crickethub.service.MatchReminderScheduler;
import com.crickethub.service.NotificationPreferenceService;
import com.crickethub.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Phase15NotificationsAndAlertsTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private NotificationPreferenceService preferenceService;
    @Autowired private FollowService followService;
    @Autowired private LiveScoringService liveScoringService;
    @Autowired private MatchReminderScheduler reminderScheduler;

    private User userA;
    private User userB;
    private Team team1;
    private Team team2;
    private Player striker;
    private Player nonStriker;
    private Player bowler;
    private Match match;

    @BeforeEach
    void setUp() {
        userA = new User();
        userA.setFullName("User Alpha");
        userA.setUsername("useralpha15");
        userA.setEmail("alpha15@crickethub.test");
        userA.setPasswordHash("hashed");
        userA = userRepository.save(userA);

        userB = new User();
        userB.setFullName("User Beta");
        userB.setUsername("userbeta15");
        userB.setEmail("beta15@crickethub.test");
        userB.setPasswordHash("hashed");
        userB = userRepository.save(userB);

        team1 = new Team();
        team1.setName("Lions XI");
        team1.setShortName("LIO");
        team1.setCity("Mumbai");
        team1.setFormat("T20");
        team1 = teamRepository.save(team1);

        team2 = new Team();
        team2.setName("Falcons XI");
        team2.setShortName("FAL");
        team2.setCity("Delhi");
        team2.setFormat("T20");
        team2 = teamRepository.save(team2);

        striker = new Player();
        striker.setFullName("Rohan Sharma");
        striker.setNationality("India");
        striker.setPlayingRole("Batter");
        striker.setCurrentTeam(team1);
        striker = playerRepository.save(striker);

        nonStriker = new Player();
        nonStriker.setFullName("Vikram Gill");
        nonStriker.setNationality("India");
        nonStriker.setPlayingRole("Batter");
        nonStriker.setCurrentTeam(team1);
        nonStriker = playerRepository.save(nonStriker);

        bowler = new Player();
        bowler.setFullName("Arjun Bumrah");
        bowler.setNationality("India");
        bowler.setPlayingRole("Bowler");
        bowler.setCurrentTeam(team2);
        bowler = playerRepository.save(bowler);

        match = new Match();
        match.setMatchTitle("Lions XI vs Falcons XI");
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(LocalDate.now());
        match.setMatchTime(LocalTime.now().plusMinutes(15).format(DateTimeFormatter.ofPattern("HH:mm")));
        match.setVenue("Wankhede");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);
    }

    @Test
    void testMatchStartWicketAndCompletionAndFavoriteNotifications() {
        followService.followTeam(userA.getId(), team1.getId());
        followService.followPlayer(userA.getId(), bowler.getId());

        // 1. Match Start & Favorite Team alert
        var score = liveScoringService.startInnings(
            match.getId(),
            new StartInningsRequest(team1.getId(), team2.getId(), striker.getId(), nonStriker.getId(), bowler.getId())
        );

        List<Notification> userANotifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.MATCH_STARTED.name().equals(n.getCategory())));
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.FAVORITE_TEAM_UPDATE.name().equals(n.getCategory())));

        // 2. Wicket & Favorite Player alert
        liveScoringService.recordDelivery(
            score.activeInningsId(),
            new RecordDeliveryRequest(0, "NONE", 0, true, "BOWLED", striker.getId(), null, null, 1, null)
        );
        userANotifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.WICKET.name().equals(n.getCategory())));
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.FAVORITE_PLAYER_UPDATE.name().equals(n.getCategory())));

        // 3. Match Completion & Result
        liveScoringService.completeMatch(match.getId());
        userANotifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId());
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.MATCH_COMPLETED.name().equals(n.getCategory())));
        assertTrue(userANotifs.stream().anyMatch(n -> NotificationType.MATCH_RESULT.name().equals(n.getCategory())));
    }

    @Test
    void testPreferencesDuplicatePreventionReadDeleteAndOwnership() {
        // Disable wicket alerts for userB
        preferenceService.updatePreferences(
            userB.getId(),
            new NotificationPreferenceDto(true, true, false, false, true, true, true, true, 30)
        );

        notificationService.notifyUserIfAllowed(
            userB,
            NotificationType.WICKET,
            "Wicket",
            "Should be blocked by preference",
            "/matches/" + match.getId(),
            match.getId(),
            null,
            null,
            "TEST_WICKET_BLOCK"
        );
        assertEquals(0, notificationService.getUnreadCount(userB.getId()));

        // Duplicate prevention via eventKey for userA
        notificationService.notifyUserIfAllowed(
            userA,
            NotificationType.MATCH_STARTED,
            "Start",
            "Match started",
            "/matches/" + match.getId(),
            match.getId(),
            null,
            null,
            "DUP_KEY_1"
        );
        notificationService.notifyUserIfAllowed(
            userA,
            NotificationType.MATCH_STARTED,
            "Start Duplicate",
            "Should be skipped",
            "/matches/" + match.getId(),
            match.getId(),
            null,
            null,
            "DUP_KEY_1"
        );
        assertEquals(1, notificationService.getUnreadCount(userA.getId()));

        Long notifId = notificationService.getUserNotifications(userA.getId(), null).get(0).id();

        // Cross-user unauthorized access blocked
        assertThrows(AccessDeniedException.class, () -> notificationService.markAsRead(userB.getId(), notifId));
        assertThrows(AccessDeniedException.class, () -> notificationService.deleteNotification(userB.getId(), notifId));

        // Mark as read & unread count
        notificationService.markAsRead(userA.getId(), notifId);
        assertEquals(0, notificationService.getUnreadCount(userA.getId()));

        // Add another, test markAllAsRead and delete
        var second = notificationService.notifyUserIfAllowed(
            userA,
            NotificationType.MATCH_RESULT,
            "Result",
            "Lions won",
            "/matches/" + match.getId(),
            match.getId(),
            null,
            null,
            "DUP_KEY_2"
        );
        assertEquals(1, notificationService.getUnreadCount(userA.getId()));
        notificationService.markAllAsRead(userA.getId());
        assertEquals(0, notificationService.getUnreadCount(userA.getId()));

        notificationService.deleteNotification(userA.getId(), second.id());
        assertFalse(notificationRepository.existsById(second.id()));
    }

    @Test
    void testScheduledMatchRemindersAvoidDuplicates() {
        reminderScheduler.processUpcomingMatchReminders();
        reminderScheduler.processUpcomingMatchReminders();

        long reminderCount = notificationRepository.findByUserIdOrderByCreatedAtDesc(userA.getId())
            .stream()
            .filter(n -> NotificationType.MATCH_STARTING_SOON.name().equals(n.getCategory()))
            .count();
        assertEquals(1, reminderCount);
    }

    @Test
    void testUnauthenticatedNotificationEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notification-preferences")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/following")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alpha15@crickethub.test", roles = "PLAYER")
    void testAuthenticatedNotificationEndpointsReturn200() throws Exception {
        mockMvc.perform(get("/api/notifications")).andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications/unread-count")).andExpect(status().isOk());
        mockMvc.perform(get("/api/notification-preferences")).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/following")).andExpect(status().isOk());
    }
}

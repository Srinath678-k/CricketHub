package com.crickethub;

import com.crickethub.dto.AdminOverviewDto;
import com.crickethub.dto.CommunityPostDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.entity.CommunityPost;
import com.crickethub.entity.CommunityPostComment;
import com.crickethub.entity.Match;
import com.crickethub.entity.Notification;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.repository.CommunityPostCommentRepository;
import com.crickethub.repository.CommunityPostRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.AdminService;
import com.crickethub.service.CommunityService;
import com.crickethub.service.MatchReminderScheduler;
import com.crickethub.service.NotificationService;
import com.crickethub.service.UserDashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class Phase37ScalabilityAndQueryTests {

    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private CommunityPostRepository postRepository;
    @Autowired private CommunityPostCommentRepository commentRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private MatchReminderScheduler reminderScheduler;
    @Autowired private CommunityService communityService;
    @Autowired private AdminService adminService;
    @Autowired private UserDashboardService dashboardService;

    private User makeUser(String prefix, boolean active) {
        User u = new User();
        u.setFullName(prefix + " Name");
        u.setUsername(prefix + "_" + System.nanoTime());
        u.setEmail(prefix + "_" + System.nanoTime() + "@crickethub.test");
        u.setPasswordHash("hashed");
        u.setAccountRole(Role.PLAYER);
        u.setActive(active);
        return userRepository.save(u);
    }

    private Match makeMatch(String status, LocalDate date, String time) {
        Team t1 = new Team();
        t1.setName("TeamA_" + System.nanoTime());
        t1.setShortName("TA" + (System.nanoTime() % 90 + 10));
        t1.setLocation("Mumbai");
        t1.setFormat("T20");
        t1 = teamRepository.save(t1);

        Team t2 = new Team();
        t2.setName("TeamB_" + System.nanoTime());
        t2.setShortName("TB" + (System.nanoTime() % 90 + 10));
        t2.setLocation("Delhi");
        t2.setFormat("T20");
        t2 = teamRepository.save(t2);

        Match m = new Match();
        m.setMatchTitle(t1.getShortName() + " vs " + t2.getShortName());
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setFormat("T20");
        m.setOvers(20);
        m.setMatchDate(date);
        m.setMatchTime(time);
        m.setVenue("Wankhede");
        m.setStatus(status);
        return matchRepository.save(m);
    }

    @Test
    void broadcastSkipsInactiveUsersAndPreventsDuplicates() {
        User activeUser = makeUser("p37_active", true);
        User inactiveUser = makeUser("p37_inactive", false);
        Match live = makeMatch("LIVE", LocalDate.now(), "19:30");

        notificationService.notifyMatchStarted(live);
        // Second call must not create duplicate notifications
        notificationService.notifyMatchStarted(live);

        List<Notification> activeNotifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(activeUser.getId());
        List<Notification> inactiveNotifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(inactiveUser.getId());

        long matchStartedCount = activeNotifs.stream()
            .filter(n -> ("MATCH_STARTED:match:" + live.getId()).equals(n.getEventKey()))
            .count();
        assertEquals(1, matchStartedCount);
        assertTrue(inactiveNotifs.isEmpty());
    }

    @Test
    void reminderSchedulerProcessesUpcomingWindowWithoutDuplicates() {
        User activeUser = makeUser("p37_rem", true);
        String soonTime = LocalTime.now().plusMinutes(10).format(DateTimeFormatter.ofPattern("HH:mm"));
        Match upcoming = makeMatch("UPCOMING", LocalDate.now(), soonTime);

        reminderScheduler.processUpcomingMatchReminders();
        reminderScheduler.processUpcomingMatchReminders();

        List<Notification> notifs = notificationRepository.findByUserIdOrderByCreatedAtDesc(activeUser.getId());
        long reminderCount = notifs.stream()
            .filter(n -> n.getEventKey() != null && n.getEventKey().startsWith("MATCH_REMINDER:match:" + upcoming.getId()))
            .count();
        assertEquals(1, reminderCount);
    }

    @Test
    void communityFeedHydratesPostsAndCommentsInBatch() {
        User author = makeUser("p37_author", true);
        CommunityPost post = new CommunityPost();
        post.setAuthor(author);
        post.setCategory("GENERAL");
        post.setTitle("Batch Test");
        post.setContent("Testing batch hydration");
        post = postRepository.save(post);

        CommunityPostComment comment = new CommunityPostComment();
        comment.setPost(post);
        comment.setAuthor(author);
        comment.setContent("Nice post!");
        commentRepository.save(comment);

        PagedResponse<CommunityPostDto> page = communityService.getPosts("ALL", null, 0, 10, null);
        assertFalse(page.items().isEmpty());
        CommunityPostDto found = page.items().stream()
            .filter(p -> p.title() != null && p.title().equals("Batch Test"))
            .findFirst()
            .orElse(null);
        assertNotNull(found);
        assertEquals(1, found.commentsCount());
        assertEquals(author.getFullName(), found.authorName());
    }

    @Test
    void adminOverviewAndDashboardQueriesWorkWithoutFindAll() {
        User u = makeUser("p37_dash", true);
        makeMatch("LIVE", LocalDate.now(), "18:00");

        AdminOverviewDto overview = adminService.getOverview();
        assertTrue(overview.totalUsers() >= 1);
        assertTrue(overview.activeMatches() >= 1);

        var dash = dashboardService.getDashboard(u.getId());
        assertNotNull(dash);
        assertFalse(dash.liveMatches().isEmpty());

        var feed = dashboardService.getFeed(u.getId(), "ALL");
        assertNotNull(feed);
        assertFalse(feed.liveMatches().isEmpty());
    }
}

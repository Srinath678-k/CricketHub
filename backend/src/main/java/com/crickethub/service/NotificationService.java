package com.crickethub.service;

import com.crickethub.dto.NotificationSummaryDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.Notification;
import com.crickethub.entity.NotificationPreference;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final FollowService followService;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
        NotificationRepository notificationRepository,
        NotificationPreferenceService preferenceService,
        FollowService followService,
        UserRepository userRepository,
        SimpMessagingTemplate messagingTemplate
    ) {
        this.notificationRepository = notificationRepository;
        this.preferenceService = preferenceService;
        this.followService = followService;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional(readOnly = true)
    public List<NotificationSummaryDto> getUserNotifications(Long userId, String category) {
        List<Notification> list = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category))
            ? notificationRepository.findByUserIdAndCategoryIgnoreCaseOrderByCreatedAtDesc(userId, category.trim())
            : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationSummaryDto markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You cannot modify another user's notification");
        }
        notification.setRead(true);
        return toDto(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }

    @Transactional
    public void deleteNotification(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You cannot delete another user's notification");
        }
        notificationRepository.delete(notification);
    }

    @Transactional
    public NotificationSummaryDto notifyUserIfAllowed(
        User user,
        NotificationType type,
        String title,
        String message,
        String targetLink,
        Long relatedMatchId,
        Long relatedTeamId,
        Long relatedPlayerId,
        String eventKey
    ) {
        if (user == null || !user.isActive()) {
            return null;
        }
        if (!isAllowedByPreference(user.getId(), type)) {
            return null;
        }
        if (eventKey != null && notificationRepository.existsByUserIdAndEventKey(user.getId(), eventKey)) {
            return null;
        }

        Notification n = new Notification();
        n.setUser(user);
        n.setCategory(type.name());
        n.setTitle(title);
        n.setDescription(message);
        n.setTargetLink(targetLink);
        n.setRelatedMatchId(relatedMatchId);
        n.setRelatedTeamId(relatedTeamId);
        n.setRelatedPlayerId(relatedPlayerId);
        n.setEventKey(eventKey);
        n.setRead(false);

        Notification saved = notificationRepository.save(n);
        NotificationSummaryDto dto = toDto(saved);
        String wsDestinationUser = (user.getPhone() != null && !user.getPhone().isBlank())
            ? user.getPhone()
            : (user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : user.getUsername());
        if (wsDestinationUser != null && !wsDestinationUser.isBlank()) {
            messagingTemplate.convertAndSendToUser(wsDestinationUser, "/queue/notifications", dto);
        }
        return dto;
    }

    @Transactional
    public void notifyMatchStarted(Match match) {
        String matchLabel = match.getTeam1().getName() + " vs " + match.getTeam2().getName();
        String link = "/matches/" + match.getId() + "/live";
        String eventKey = "MATCH_STARTED:match:" + match.getId();

        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.MATCH_STARTED,
                "Match Started: " + matchLabel,
                matchLabel + " is now LIVE at " + match.getVenue() + ".",
                link,
                match.getId(),
                null,
                null,
                eventKey
            );
        }

        notifyTeamFollowers(
            match.getTeam1(),
            "Favorite Team Live: " + match.getTeam1().getName(),
            match.getTeam1().getName() + " has started playing against " + match.getTeam2().getName() + ".",
            link,
            match.getId(),
            "FAV_TEAM_START:match:" + match.getId() + ":team:" + match.getTeam1().getId()
        );
        notifyTeamFollowers(
            match.getTeam2(),
            "Favorite Team Live: " + match.getTeam2().getName(),
            match.getTeam2().getName() + " has started playing against " + match.getTeam1().getName() + ".",
            link,
            match.getId(),
            "FAV_TEAM_START:match:" + match.getId() + ":team:" + match.getTeam2().getId()
        );
    }

    @Transactional
    public void notifyWicket(Match match, Long inningsId, int seq, Player dismissed, Player bowler, String wicketType, int runs, int wickets) {
        String matchLabel = match.getTeam1().getShortName() + " vs " + match.getTeam2().getShortName();
        String link = "/matches/" + match.getId() + "/live";
        String dismissedName = dismissed != null ? dismissed.getFullName() : "Batter";
        String bowlerName = bowler != null ? bowler.getFullName() : "Bowler";
        String message = dismissedName + " (" + wicketType + ")! Score: " + runs + "/" + wickets + " (" + matchLabel + ").";

        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.WICKET,
                "WICKET! " + dismissedName + " out",
                message,
                link,
                match.getId(),
                null,
                dismissed != null ? dismissed.getId() : null,
                "WICKET:innings:" + inningsId + ":seq:" + seq
            );
        }

        if (bowler != null) {
            notifyPlayerFollowers(
                bowler,
                "Favorite Player Wicket: " + bowlerName,
                bowlerName + " dismissed " + dismissedName + " in " + matchLabel + ".",
                "/players/" + bowler.getId(),
                match.getId(),
                "FAV_PLAYER_WICKET:innings:" + inningsId + ":seq:" + seq + ":player:" + bowler.getId()
            );
        }
    }

    @Transactional
    public void notifyBoundary(Match match, Long inningsId, int seq, Player striker, int runsScored) {
        String link = "/matches/" + match.getId() + "/live";
        String batterName = striker != null ? striker.getFullName() : "Batter";
        String label = runsScored == 6 ? "SIX!" : "FOUR!";
        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.BOUNDARY,
                label + " by " + batterName,
                batterName + " smashed a " + (runsScored == 6 ? "maximum (6)" : "boundary (4)") + "!",
                link,
                match.getId(),
                null,
                striker != null ? striker.getId() : null,
                "BOUNDARY:innings:" + inningsId + ":seq:" + seq
            );
        }
    }

    @Transactional
    public void notifyBatterMilestone(Match match, Long inningsId, Player batter, int totalRuns, boolean isCentury) {
        if (batter == null) return;
        NotificationType type = isCentury ? NotificationType.CENTURY : NotificationType.FIFTY;
        String title = (isCentury ? "CENTURY! " : "FIFTY! ") + batter.getFullName();
        String message = batter.getFullName() + " reached " + totalRuns + " runs in "
            + match.getTeam1().getShortName() + " vs " + match.getTeam2().getShortName() + ".";
        String link = "/matches/" + match.getId() + "/live";
        String eventKey = type.name() + ":innings:" + inningsId + ":player:" + batter.getId();

        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                type,
                title,
                message,
                link,
                match.getId(),
                null,
                batter.getId(),
                eventKey
            );
        }

        notifyPlayerFollowers(
            batter,
            "Favorite Player Milestone: " + batter.getFullName(),
            message,
            "/players/" + batter.getId(),
            match.getId(),
            "FAV_PLAYER_" + eventKey
        );
    }

    @Transactional
    public void notifyInningsCompleted(Match match, Long inningsId, int inningsNumber, String battingTeamName, int runs, int wickets, String overs) {
        String link = "/matches/" + match.getId() + "/live";
        String title = "Innings " + inningsNumber + " Completed";
        String message = battingTeamName + " finished on " + runs + "/" + wickets + " (" + overs + " ov).";
        String eventKey = "INNINGS_COMPLETED:innings:" + inningsId;

        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.INNINGS_COMPLETED,
                title,
                message,
                link,
                match.getId(),
                null,
                null,
                eventKey
            );
        }
    }

    @Transactional
    public void notifyMatchCompleted(Match match) {
        String matchLabel = match.getTeam1().getName() + " vs " + match.getTeam2().getName();
        String link = "/matches/" + match.getId();
        String result = match.getResultSummary() != null ? match.getResultSummary() : "Match concluded";

        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.MATCH_COMPLETED,
                "Match Completed: " + matchLabel,
                result,
                link,
                match.getId(),
                null,
                null,
                "MATCH_COMPLETED:match:" + match.getId()
            );
            notifyUserIfAllowed(
                user,
                NotificationType.MATCH_RESULT,
                "Match Result: " + matchLabel,
                result,
                link,
                match.getId(),
                null,
                null,
                "MATCH_RESULT:match:" + match.getId()
            );
        }

        notifyTeamFollowers(
            match.getTeam1(),
            "Favorite Team Result: " + match.getTeam1().getName(),
            matchLabel + " — " + result,
            link,
            match.getId(),
            "FAV_TEAM_RESULT:match:" + match.getId() + ":team:" + match.getTeam1().getId()
        );
        notifyTeamFollowers(
            match.getTeam2(),
            "Favorite Team Result: " + match.getTeam2().getName(),
            matchLabel + " — " + result,
            link,
            match.getId(),
            "FAV_TEAM_RESULT:match:" + match.getId() + ":team:" + match.getTeam2().getId()
        );
    }

    @Transactional
    public void notifyTournamentUpdate(Tournament tournament, String title, String message, String eventKey) {
        if (tournament == null) return;
        String link = "/tournaments/" + tournament.getId();
        for (User user : userRepository.findAll()) {
            notifyUserIfAllowed(
                user,
                NotificationType.TOURNAMENT_UPDATE,
                title,
                message,
                link,
                null,
                null,
                null,
                eventKey
            );
        }
    }

    private void notifyTeamFollowers(Team team, String title, String message, String link, Long matchId, String eventKey) {
        if (team == null) return;
        Map<Long, User> uniqueUsers = new LinkedHashMap<>();
        for (User u : followService.getTeamFollowers(team.getId())) {
            uniqueUsers.put(u.getId(), u);
        }
        for (User u : uniqueUsers.values()) {
            notifyUserIfAllowed(
                u,
                NotificationType.FAVORITE_TEAM_UPDATE,
                title,
                message,
                link,
                matchId,
                team.getId(),
                null,
                eventKey
            );
        }
    }

    private void notifyPlayerFollowers(Player player, String title, String message, String link, Long matchId, String eventKey) {
        if (player == null) return;
        Map<Long, User> uniqueUsers = new LinkedHashMap<>();
        for (User u : followService.getPlayerFollowers(player.getId())) {
            uniqueUsers.put(u.getId(), u);
        }
        for (User u : uniqueUsers.values()) {
            notifyUserIfAllowed(
                u,
                NotificationType.FAVORITE_PLAYER_UPDATE,
                title,
                message,
                link,
                matchId,
                null,
                player.getId(),
                eventKey
            );
        }
    }

    private boolean isAllowedByPreference(Long userId, NotificationType type) {
        NotificationPreference pref = preferenceService.getOrCreateEntity(userId);
        return switch (type) {
            case MATCH_STARTING_SOON -> pref.isMatchReminders();
            case MATCH_STARTED, INNINGS_COMPLETED, MATCH_COMPLETED, MATCH_RESULT -> pref.isLiveScoreUpdates();
            case WICKET -> pref.isWicketAlerts();
            case BOUNDARY -> pref.isBoundaryAlerts();
            case FIFTY, CENTURY -> pref.isPlayerMilestones();
            case FAVORITE_TEAM_UPDATE -> pref.isFavoriteTeamAlerts();
            case FAVORITE_PLAYER_UPDATE -> pref.isFavoritePlayerAlerts();
            case TOURNAMENT_UPDATE -> pref.isTournamentUpdates();
            case COMMUNITY_INTERACTION -> true;
        };
    }

    private NotificationSummaryDto toDto(Notification n) {
        return new NotificationSummaryDto(
            n.getId(),
            n.getUser() != null ? n.getUser().getId() : null,
            n.getCategory(),
            n.getCategory(),
            n.getTitle(),
            n.getDescription(),
            n.getDescription(),
            n.getTargetLink(),
            n.getRelatedMatchId(),
            n.getRelatedTeamId(),
            n.getRelatedPlayerId(),
            n.isRead(),
            n.getCreatedAt()
        );
    }
}

package com.crickethub.service;

import com.crickethub.entity.Match;
import com.crickethub.entity.NotificationPreference;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.NotificationPreferenceRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class MatchReminderScheduler {

    private static final int USER_BATCH_SIZE = 100;
    private static final int DEFAULT_REMINDER_MINUTES = 30;
    private static final List<DateTimeFormatter> TIME_FORMATTERS = List.of(
        DateTimeFormatter.ofPattern("HH:mm"),
        DateTimeFormatter.ofPattern("H:mm"),
        DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    );

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final NotificationService notificationService;

    public MatchReminderScheduler(
        MatchRepository matchRepository,
        UserRepository userRepository,
        NotificationPreferenceRepository preferenceRepository,
        NotificationService notificationService
    ) {
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 120000)
    public void processUpcomingMatchReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<Match> upcomingMatches = matchRepository.findByStatusIgnoreCaseAndMatchDateBetween(
            "UPCOMING",
            today,
            today.plusDays(1)
        );

        if (upcomingMatches.isEmpty()) {
            return;
        }

        int page = 0;
        Page<User> userBatch;
        do {
            userBatch = userRepository.findByActiveTrue(PageRequest.of(page, USER_BATCH_SIZE));
            List<User> users = userBatch.getContent();
            if (users.isEmpty()) {
                break;
            }

            List<Long> userIds = users.stream().map(User::getId).toList();
            Map<Long, NotificationPreference> prefMap = new HashMap<>();
            for (NotificationPreference pref : preferenceRepository.findByUserIdIn(userIds)) {
                prefMap.put(pref.getUser().getId(), pref);
            }

            for (Match match : upcomingMatches) {
                LocalDateTime scheduledAt = parseMatchDateTime(match);
                if (scheduledAt == null) {
                    continue;
                }
                long minutesUntilStart = Duration.between(now, scheduledAt).toMinutes();
                if (minutesUntilStart < 0) {
                    continue;
                }

                String matchLabel = match.getTeam1().getName() + " vs " + match.getTeam2().getName();
                for (User user : users) {
                    NotificationPreference pref = prefMap.get(user.getId());
                    boolean remindersEnabled = pref == null || pref.isMatchReminders();
                    int reminderMinutes = pref != null ? pref.getReminderMinutesBefore() : DEFAULT_REMINDER_MINUTES;
                    if (!remindersEnabled || minutesUntilStart > reminderMinutes) {
                        continue;
                    }
                    String eventKey = "MATCH_REMINDER:match:" + match.getId()
                        + ":interval:" + reminderMinutes;
                    try {
                        notificationService.notifyUserIfAllowed(
                            user,
                            NotificationType.MATCH_STARTING_SOON,
                            "Match Starting Soon: " + matchLabel,
                            matchLabel + " starts in about " + Math.max(1, minutesUntilStart) + " min at " + match.getVenue() + ".",
                            "/matches/" + match.getId(),
                            match.getId(),
                            null,
                            null,
                            eventKey
                        );
                    } catch (Exception ignored) {
                        // Prevent one failed user notification from aborting the batch
                    }
                }
            }
            page++;
        } while (userBatch.hasNext());
    }

    private LocalDateTime parseMatchDateTime(Match match) {
        if (match.getMatchDate() == null || match.getMatchTime() == null || match.getMatchTime().isBlank()) {
            return null;
        }
        String rawTime = match.getMatchTime().trim().toUpperCase(Locale.ENGLISH);
        for (DateTimeFormatter formatter : TIME_FORMATTERS) {
            try {
                LocalTime time = LocalTime.parse(rawTime, formatter);
                return LocalDateTime.of(match.getMatchDate(), time);
            } catch (Exception ignored) {
                // Try next format
            }
        }
        return null;
    }
}

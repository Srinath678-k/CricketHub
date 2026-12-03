package com.crickethub.service;

import com.crickethub.entity.Match;
import com.crickethub.entity.NotificationPreference;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.User;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class MatchReminderScheduler {

    private static final List<DateTimeFormatter> TIME_FORMATTERS = List.of(
        DateTimeFormatter.ofPattern("HH:mm"),
        DateTimeFormatter.ofPattern("H:mm"),
        DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    );

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final NotificationPreferenceService preferenceService;
    private final NotificationService notificationService;

    public MatchReminderScheduler(
        MatchRepository matchRepository,
        UserRepository userRepository,
        NotificationPreferenceService preferenceService,
        NotificationService notificationService
    ) {
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.preferenceService = preferenceService;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processUpcomingMatchReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Match> upcomingMatches = matchRepository.findAll().stream()
            .filter(m -> "UPCOMING".equalsIgnoreCase(m.getStatus()))
            .toList();

        if (upcomingMatches.isEmpty()) {
            return;
        }

        List<User> users = userRepository.findAll().stream()
            .filter(User::isActive)
            .toList();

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
                NotificationPreference pref = preferenceService.getOrCreateEntity(user.getId());
                if (!pref.isMatchReminders()) {
                    continue;
                }
                if (minutesUntilStart <= pref.getReminderMinutesBefore()) {
                    String eventKey = "MATCH_REMINDER:match:" + match.getId()
                        + ":interval:" + pref.getReminderMinutesBefore();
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
                }
            }
        }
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

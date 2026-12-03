package com.crickethub.service;

import com.crickethub.dto.NotificationPreferenceDto;
import com.crickethub.entity.NotificationPreference;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.NotificationPreferenceRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public NotificationPreferenceService(
        NotificationPreferenceRepository preferenceRepository,
        UserRepository userRepository
    ) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NotificationPreference getOrCreateEntity(Long userId) {
        return preferenceRepository.findByUserId(userId)
            .orElseGet(() -> {
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
                NotificationPreference pref = new NotificationPreference();
                pref.setUser(user);
                return preferenceRepository.save(pref);
            });
    }

    @Transactional
    public NotificationPreferenceDto getPreferences(Long userId) {
        return toDto(getOrCreateEntity(userId));
    }

    @Transactional
    public NotificationPreferenceDto updatePreferences(Long userId, NotificationPreferenceDto req) {
        NotificationPreference pref = getOrCreateEntity(userId);
        pref.setMatchReminders(req.matchReminders());
        pref.setLiveScoreUpdates(req.liveScoreUpdates());
        pref.setWicketAlerts(req.wicketAlerts());
        pref.setBoundaryAlerts(req.boundaryAlerts());
        pref.setPlayerMilestones(req.playerMilestones());
        pref.setFavoriteTeamAlerts(req.favoriteTeamAlerts());
        pref.setFavoritePlayerAlerts(req.favoritePlayerAlerts());
        pref.setTournamentUpdates(req.tournamentUpdates());
        if (req.reminderMinutesBefore() >= 5 && req.reminderMinutesBefore() <= 1440) {
            pref.setReminderMinutesBefore(req.reminderMinutesBefore());
        }
        return toDto(preferenceRepository.save(pref));
    }

    public NotificationPreferenceDto toDto(NotificationPreference pref) {
        return new NotificationPreferenceDto(
            pref.isMatchReminders(),
            pref.isLiveScoreUpdates(),
            pref.isWicketAlerts(),
            pref.isBoundaryAlerts(),
            pref.isPlayerMilestones(),
            pref.isFavoriteTeamAlerts(),
            pref.isFavoritePlayerAlerts(),
            pref.isTournamentUpdates(),
            pref.getReminderMinutesBefore()
        );
    }
}

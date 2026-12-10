package com.crickethub.service;

import com.crickethub.dto.NotificationPreferenceDto;
import com.crickethub.entity.NotificationPreference;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.NotificationPreferenceRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate requiresNewTx;

    public NotificationPreferenceService(
        NotificationPreferenceRepository preferenceRepository,
        UserRepository userRepository,
        PlatformTransactionManager transactionManager
    ) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public NotificationPreference getOrCreateEntity(Long userId) {
        Optional<NotificationPreference> existing = preferenceRepository.findByUserId(userId);
        if (existing.isPresent()) {
            return existing.get();
        }
        boolean userCommitted = Boolean.TRUE.equals(
            requiresNewTx.execute(status -> userRepository.existsById(userId))
        );
        if (!userCommitted) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
            NotificationPreference pref = new NotificationPreference();
            pref.setUser(user);
            return preferenceRepository.save(pref);
        }
        try {
            NotificationPreference created = requiresNewTx.execute(status -> {
                Optional<NotificationPreference> doubleCheck = preferenceRepository.findByUserId(userId);
                if (doubleCheck.isPresent()) {
                    return doubleCheck.get();
                }
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
                NotificationPreference pref = new NotificationPreference();
                pref.setUser(user);
                return preferenceRepository.saveAndFlush(pref);
            });
            if (created != null) {
                return created;
            }
        } catch (DataIntegrityViolationException ex) {
            // Concurrent insert by another thread; re-fetch below
        }
        return preferenceRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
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

package com.crickethub.service;

import com.crickethub.dto.UserPreferenceDto;
import com.crickethub.entity.User;
import com.crickethub.entity.UserPreference;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserPreferenceRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserPreferenceService {

    private final UserPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public UserPreferenceService(
        UserPreferenceRepository preferenceRepository,
        UserRepository userRepository
    ) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public UserPreferenceDto getPreferences(Long userId) {
        UserPreference pref = preferenceRepository.findByUserId(userId)
            .orElseGet(() -> {
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                UserPreference created = new UserPreference();
                created.setUser(user);
                return preferenceRepository.save(created);
            });
        return toDto(pref);
    }

    @Transactional
    public UserPreferenceDto updatePreferences(Long userId, UserPreferenceDto req) {
        UserPreference pref = preferenceRepository.findByUserId(userId)
            .orElseGet(() -> {
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                UserPreference created = new UserPreference();
                created.setUser(user);
                return created;
            });

        if (req.preferredFormat() != null && !req.preferredFormat().isBlank()) {
            pref.setPreferredFormat(req.preferredFormat().trim());
        }
        pref.setFavoriteTournamentId(req.favoriteTournamentId());
        pref.setPreferredCountry(req.preferredCountry() != null ? req.preferredCountry().trim() : null);
        if (req.dashboardLayout() != null && !req.dashboardLayout().isBlank()) {
            pref.setDashboardLayout(req.dashboardLayout().trim().toUpperCase());
        }
        if (req.theme() != null && !req.theme().isBlank()) {
            pref.setTheme(req.theme().trim().toUpperCase());
        }

        return toDto(preferenceRepository.save(pref));
    }

    private UserPreferenceDto toDto(UserPreference pref) {
        return new UserPreferenceDto(
            pref.getPreferredFormat(),
            pref.getFavoriteTournamentId(),
            pref.getPreferredCountry(),
            pref.getDashboardLayout(),
            pref.getTheme()
        );
    }
}

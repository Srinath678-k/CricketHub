package com.crickethub.service;

import com.crickethub.dto.UserActivityDto;
import com.crickethub.entity.User;
import com.crickethub.entity.UserActivity;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserActivityRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UserActivityService {

    private static final Set<String> ALLOWED_TYPES = Set.of("PLAYER", "TEAM", "MATCH", "TOURNAMENT");

    private final UserActivityRepository activityRepository;
    private final UserRepository userRepository;

    public UserActivityService(
        UserActivityRepository activityRepository,
        UserRepository userRepository
    ) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public UserActivityDto recordActivity(Long userId, UserActivityDto.RecordActivityRequest req) {
        String normalizedType = req.entityType().trim().toUpperCase(Locale.ENGLISH);
        if (!ALLOWED_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Unsupported activity entity type: " + req.entityType());
        }

        UserActivity activity = activityRepository
            .findByUserIdAndEntityTypeAndEntityId(userId, normalizedType, req.entityId())
            .orElseGet(() -> {
                User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                UserActivity created = new UserActivity();
                created.setUser(user);
                created.setEntityType(normalizedType);
                created.setEntityId(req.entityId());
                return created;
            });

        activity.setEntityTitle(req.entityTitle().trim());
        activity.setTargetLink(req.targetLink());
        activity.setViewedAt(Instant.now());

        return toDto(activityRepository.save(activity));
    }

    @Transactional(readOnly = true)
    public List<UserActivityDto> getRecentActivity(Long userId) {
        return activityRepository.findTop20ByUserIdOrderByViewedAtDesc(userId)
            .stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public void clearActivity(Long userId) {
        activityRepository.deleteByUserId(userId);
    }

    private UserActivityDto toDto(UserActivity a) {
        return new UserActivityDto(
            a.getId(),
            a.getEntityType(),
            a.getEntityId(),
            a.getEntityTitle(),
            a.getTargetLink(),
            a.getViewedAt()
        );
    }
}

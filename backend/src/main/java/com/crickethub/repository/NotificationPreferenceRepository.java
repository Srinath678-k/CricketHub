package com.crickethub.repository;

import com.crickethub.entity.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {
    Optional<NotificationPreference> findByUserId(Long userId);

    List<NotificationPreference> findByUserIdIn(Collection<Long> userIds);
}

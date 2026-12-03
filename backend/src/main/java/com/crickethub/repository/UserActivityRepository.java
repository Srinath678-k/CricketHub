package com.crickethub.repository;

import com.crickethub.entity.UserActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserActivityRepository extends JpaRepository<UserActivity, Long> {
    List<UserActivity> findTop20ByUserIdOrderByViewedAtDesc(Long userId);

    Optional<UserActivity> findByUserIdAndEntityTypeAndEntityId(Long userId, String entityType, Long entityId);

    void deleteByUserId(Long userId);
}

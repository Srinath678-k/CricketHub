package com.crickethub.repository;

import com.crickethub.entity.UserPlayerFollow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserPlayerFollowRepository extends JpaRepository<UserPlayerFollow, Long> {
    List<UserPlayerFollow> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<UserPlayerFollow> findByPlayerId(Long playerId);

    Optional<UserPlayerFollow> findByUserIdAndPlayerId(Long userId, Long playerId);

    boolean existsByUserIdAndPlayerId(Long userId, Long playerId);
}

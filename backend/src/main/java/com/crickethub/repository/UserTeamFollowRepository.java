package com.crickethub.repository;

import com.crickethub.entity.UserTeamFollow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserTeamFollowRepository extends JpaRepository<UserTeamFollow, Long> {
    List<UserTeamFollow> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<UserTeamFollow> findByTeamId(Long teamId);

    Optional<UserTeamFollow> findByUserIdAndTeamId(Long userId, Long teamId);

    boolean existsByUserIdAndTeamId(Long userId, Long teamId);
}

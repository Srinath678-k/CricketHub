package com.crickethub.repository;

import com.crickethub.entity.UserTournamentFollow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserTournamentFollowRepository extends JpaRepository<UserTournamentFollow, Long> {
    List<UserTournamentFollow> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<UserTournamentFollow> findByUserIdAndTournamentId(Long userId, Long tournamentId);

    boolean existsByUserIdAndTournamentId(Long userId, Long tournamentId);
}

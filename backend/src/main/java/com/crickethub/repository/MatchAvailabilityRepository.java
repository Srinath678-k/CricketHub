package com.crickethub.repository;

import com.crickethub.entity.MatchAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchAvailabilityRepository extends JpaRepository<MatchAvailability, Long> {
    List<MatchAvailability> findByMatchIdOrderByUpdatedAtDesc(Long matchId);

    Optional<MatchAvailability> findByMatchIdAndUserId(Long matchId, Long userId);
}

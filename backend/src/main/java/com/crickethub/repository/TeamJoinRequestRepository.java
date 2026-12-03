package com.crickethub.repository;

import com.crickethub.entity.TeamJoinRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamJoinRequestRepository extends JpaRepository<TeamJoinRequest, Long> {
    List<TeamJoinRequest> findByTeamIdOrderByCreatedAtDesc(Long teamId);

    List<TeamJoinRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByTeamIdAndUserIdAndStatusIgnoreCase(Long teamId, Long userId, String status);
}

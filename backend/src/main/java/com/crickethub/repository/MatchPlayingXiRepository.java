package com.crickethub.repository;

import com.crickethub.entity.MatchPlayingXi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchPlayingXiRepository extends JpaRepository<MatchPlayingXi, Long> {
    List<MatchPlayingXi> findByMatchIdAndTeamIdOrderByBattingOrderAsc(Long matchId, Long teamId);

    List<MatchPlayingXi> findByMatchIdOrderByTeamIdAscBattingOrderAsc(Long matchId);

    void deleteByMatchIdAndTeamId(Long matchId, Long teamId);
}

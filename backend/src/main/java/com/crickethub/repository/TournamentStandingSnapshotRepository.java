package com.crickethub.repository;

import com.crickethub.entity.TournamentStandingSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TournamentStandingSnapshotRepository extends JpaRepository<TournamentStandingSnapshot, Long> {
    List<TournamentStandingSnapshot> findByTournamentIdAndTeamIdOrderByRecordedAtAsc(Long tournamentId, Long teamId);
}

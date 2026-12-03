package com.crickethub.repository;

import com.crickethub.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long>, JpaSpecificationExecutor<Match> {
    List<Match> findByStatusIgnoreCase(String status);

    List<Match> findByTournamentIdOrderByMatchDateAscMatchTimeAsc(Long tournamentId);

    List<Match> findByStatusIgnoreCaseOrderByMatchDateAscMatchTimeAsc(String status);

    @Query("""
        SELECT COUNT(m) > 0 FROM Match m
        WHERE m.tournament.id = :tournamentId
        AND m.matchDate = :matchDate
        AND m.matchTime = :matchTime
        AND ((m.team1.id = :team1Id AND m.team2.id = :team2Id)
          OR (m.team1.id = :team2Id AND m.team2.id = :team1Id))
    """)
    boolean existsDuplicateFixture(
        @Param("tournamentId") Long tournamentId,
        @Param("team1Id") Long team1Id,
        @Param("team2Id") Long team2Id,
        @Param("matchDate") LocalDate matchDate,
        @Param("matchTime") String matchTime
    );
}

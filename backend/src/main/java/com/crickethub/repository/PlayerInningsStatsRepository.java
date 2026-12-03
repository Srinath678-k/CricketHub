package com.crickethub.repository;

import com.crickethub.entity.PlayerInningsStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlayerInningsStatsRepository extends JpaRepository<PlayerInningsStats, Long> {
    List<PlayerInningsStats> findByInningsIdOrderByBattingOrderAscIdAsc(Long inningsId);
    Optional<PlayerInningsStats> findByInningsIdAndPlayerId(Long inningsId, Long playerId);

    @Query("""
        SELECT s FROM PlayerInningsStats s
        JOIN FETCH s.innings i
        JOIN FETCH i.match m
        LEFT JOIN FETCH m.tournament t
        WHERE s.player.id = :playerId
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        ORDER BY m.matchDate DESC, i.inningsNumber ASC
    """)
    List<PlayerInningsStats> findFilteredByPlayer(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId
    );

    @Query("""
        SELECT s FROM PlayerInningsStats s
        JOIN FETCH s.player p
        LEFT JOIN FETCH p.currentTeam ct
        JOIN FETCH s.innings i
        JOIN FETCH i.match m
        LEFT JOIN FETCH m.tournament t
        WHERE LOWER(m.status) = 'completed'
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:country IS NULL OR LOWER(p.nationality) = LOWER(:country))
        AND (:teamId IS NULL OR ct.id = :teamId OR i.battingTeam.id = :teamId OR i.bowlingTeam.id = :teamId)
        AND (:startDate IS NULL OR m.matchDate >= :startDate)
        AND (:endDate IS NULL OR m.matchDate <= :endDate)
    """)
    List<PlayerInningsStats> findCompletedMatchStats(
        @Param("format") String format,
        @Param("tournamentId") Long tournamentId,
        @Param("season") String season,
        @Param("country") String country,
        @Param("teamId") Long teamId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
}

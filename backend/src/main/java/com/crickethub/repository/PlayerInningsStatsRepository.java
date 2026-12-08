package com.crickethub.repository;

import com.crickethub.entity.PlayerInningsStats;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlayerInningsStatsRepository extends JpaRepository<PlayerInningsStats, Long> {
    List<PlayerInningsStats> findByInningsIdOrderByBattingOrderAscIdAsc(Long inningsId);
    Optional<PlayerInningsStats> findByInningsIdAndPlayerId(Long inningsId, Long playerId);

    default List<PlayerInningsStats> findFilteredByPlayer(
        Long playerId,
        String format,
        String season,
        Long tournamentId
    ) {
        return findCompletedByPlayer(playerId, format, season, tournamentId, null, null);
    }

    @Query("""
        SELECT s FROM PlayerInningsStats s
        JOIN FETCH s.innings i
        JOIN FETCH i.battingTeam bt
        JOIN FETCH i.bowlingTeam bw
        JOIN FETCH i.match m
        LEFT JOIN FETCH m.team1 t1
        LEFT JOIN FETCH m.team2 t2
        LEFT JOIN FETCH m.tournament t
        WHERE s.player.id = :playerId
        AND LOWER(m.status) IN ('completed', 'live')
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        AND (:startDate IS NULL OR m.matchDate >= :startDate)
        AND (:endDate IS NULL OR m.matchDate <= :endDate)
        ORDER BY m.matchDate DESC, i.inningsNumber ASC
    """)
    List<PlayerInningsStats> findActiveOrCompletedByPlayer(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        SELECT s FROM PlayerInningsStats s
        JOIN FETCH s.innings i
        JOIN FETCH i.battingTeam bt
        JOIN FETCH i.bowlingTeam bw
        JOIN FETCH i.match m
        LEFT JOIN FETCH m.team1 t1
        LEFT JOIN FETCH m.team2 t2
        LEFT JOIN FETCH m.tournament t
        WHERE s.player.id = :playerId
        AND LOWER(m.status) = 'completed'
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        AND (:startDate IS NULL OR m.matchDate >= :startDate)
        AND (:endDate IS NULL OR m.matchDate <= :endDate)
        ORDER BY m.matchDate DESC, i.inningsNumber ASC
    """)
    List<PlayerInningsStats> findCompletedByPlayer(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query(
        value = """
            SELECT s FROM PlayerInningsStats s
            JOIN FETCH s.innings i
            JOIN FETCH i.battingTeam bt
            JOIN FETCH i.bowlingTeam bw
            JOIN FETCH i.match m
            LEFT JOIN FETCH m.team1 t1
            LEFT JOIN FETCH m.team2 t2
            LEFT JOIN FETCH m.tournament t
            WHERE s.player.id = :playerId
            AND LOWER(m.status) = 'completed'
            AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
            AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
            AND (:tournamentId IS NULL OR t.id = :tournamentId)
            AND (:startDate IS NULL OR m.matchDate >= :startDate)
            AND (:endDate IS NULL OR m.matchDate <= :endDate)
            ORDER BY m.matchDate DESC, i.inningsNumber ASC
        """,
        countQuery = """
            SELECT COUNT(s) FROM PlayerInningsStats s
            JOIN s.innings i
            JOIN i.match m
            LEFT JOIN m.tournament t
            WHERE s.player.id = :playerId
            AND LOWER(m.status) = 'completed'
            AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
            AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
            AND (:tournamentId IS NULL OR t.id = :tournamentId)
            AND (:startDate IS NULL OR m.matchDate >= :startDate)
            AND (:endDate IS NULL OR m.matchDate <= :endDate)
        """
    )
    Page<PlayerInningsStats> findCompletedByPlayerPaged(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        Pageable pageable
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

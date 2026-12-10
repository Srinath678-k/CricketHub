package com.crickethub.repository;

import com.crickethub.entity.BallDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BallDeliveryRepository extends JpaRepository<BallDelivery, Long> {
    List<BallDelivery> findByInningsIdOrderBySequenceNumberDesc(Long inningsId);
    List<BallDelivery> findByInningsIdOrderBySequenceNumberAsc(Long inningsId);
    Optional<BallDelivery> findTopByInningsIdOrderBySequenceNumberDesc(Long inningsId);
    Optional<BallDelivery> findByInningsIdAndClientDeliveryId(Long inningsId, String clientDeliveryId);
    boolean existsByInningsIdAndSequenceNumber(Long inningsId, Integer sequenceNumber);

    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN UPPER(d.extraType) = 'WIDE' THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN UPPER(d.extraType) = 'NO_BALL' THEN 1L ELSE 0L END), 0L)
        FROM BallDelivery d
        JOIN d.innings i
        JOIN i.match m
        LEFT JOIN m.tournament t
        WHERE d.bowler.id = :playerId
        AND LOWER(m.status) = 'completed'
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        AND (:startDate IS NULL OR m.matchDate >= :startDate)
        AND (:endDate IS NULL OR m.matchDate <= :endDate)
    """)
    Object[] sumBowlerExtras(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN d.wicket = true AND UPPER(d.wicketType) = 'CAUGHT' AND d.fielder.id = :playerId THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN d.wicket = true AND UPPER(d.wicketType) = 'RUN_OUT' AND (d.fielder.id = :playerId OR d.assistFielder.id = :playerId) THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN d.wicket = true AND UPPER(d.wicketType) = 'STUMPED' AND d.fielder.id = :playerId THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN d.wicket = true AND UPPER(d.wicketType) IN ('CAUGHT', 'RUN_OUT', 'STUMPED') AND d.fielder IS NOT NULL THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN d.wicket = true AND UPPER(d.wicketType) IN ('CAUGHT', 'RUN_OUT', 'STUMPED') AND d.fielder IS NULL THEN 1L ELSE 0L END), 0L)
        FROM BallDelivery d
        JOIN d.innings i
        JOIN i.match m
        LEFT JOIN m.tournament t
        WHERE LOWER(m.status) = 'completed'
        AND (:format IS NULL OR LOWER(m.format) = LOWER(:format))
        AND (:season IS NULL OR LOWER(t.season) = LOWER(:season))
        AND (:tournamentId IS NULL OR t.id = :tournamentId)
        AND (:startDate IS NULL OR m.matchDate >= :startDate)
        AND (:endDate IS NULL OR m.matchDate <= :endDate)
        AND (
            d.fielder.id = :playerId
            OR d.assistFielder.id = :playerId
            OR EXISTS (
                SELECT 1 FROM PlayerInningsStats s
                WHERE s.innings.match.id = m.id AND s.player.id = :playerId
            )
        )
    """)
    Object[] sumFieldingStats(
        @Param("playerId") Long playerId,
        @Param("format") String format,
        @Param("season") String season,
        @Param("tournamentId") Long tournamentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
}

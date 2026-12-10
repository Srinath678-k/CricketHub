package com.crickethub.repository;

import com.crickethub.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long>, JpaSpecificationExecutor<Match> {
    @Override
    @EntityGraph(attributePaths = {"team1", "team2", "tournament", "createdBy"})
    Page<Match> findAll(Specification<Match> spec, Pageable pageable);

    List<Match> findByStatusIgnoreCase(String status);

    long countByStatusIgnoreCase(String status);

    long countByCreatedAtAfter(Instant since);

    List<Match> findByStatusIgnoreCaseAndMatchDateBetween(String status, LocalDate startDate, LocalDate endDate);

    List<Match> findByStatusIgnoreCaseOrderByMatchDateDesc(String status, Pageable pageable);

    List<Match> findByStatusIgnoreCaseOrderByMatchDateAsc(String status, Pageable pageable);

    @Query("""
        SELECT m FROM Match m
        WHERE UPPER(m.status) = UPPER(:status)
          AND (m.team1.id IN :teamIds OR m.team2.id IN :teamIds)
        ORDER BY m.matchDate ASC
    """)
    List<Match> findByStatusAndTeamIdsAsc(
        @Param("status") String status,
        @Param("teamIds") Collection<Long> teamIds,
        Pageable pageable
    );

    @Query("""
        SELECT m FROM Match m
        WHERE UPPER(m.status) = UPPER(:status)
          AND (m.team1.id IN :teamIds OR m.team2.id IN :teamIds)
        ORDER BY m.matchDate DESC
    """)
    List<Match> findByStatusAndTeamIdsDesc(
        @Param("status") String status,
        @Param("teamIds") Collection<Long> teamIds,
        Pageable pageable
    );

    List<Match> findByTournamentIdOrderByMatchDateAscMatchTimeAsc(Long tournamentId);

    List<Match> findByStatusIgnoreCaseOrderByMatchDateAscMatchTimeAsc(String status);

    boolean existsByTeam1IdOrTeam2Id(Long team1Id, Long team2Id);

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

    @Query("""
        SELECT COUNT(m) > 0 FROM Match m
        WHERE m.matchDate = :matchDate
          AND m.matchTime = :matchTime
          AND UPPER(m.status) <> 'ABANDONED'
          AND (:excludeId IS NULL OR m.id <> :excludeId)
          AND (m.team1.id IN (:team1Id, :team2Id) OR m.team2.id IN (:team1Id, :team2Id))
    """)
    boolean existsConflictingFixture(
        @Param("excludeId") Long excludeId,
        @Param("team1Id") Long team1Id,
        @Param("team2Id") Long team2Id,
        @Param("matchDate") LocalDate matchDate,
        @Param("matchTime") String matchTime
    );
}

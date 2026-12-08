package com.crickethub.repository;

import com.crickethub.entity.TournamentTeamRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TournamentTeamRegistrationRepository extends JpaRepository<TournamentTeamRegistration, Long> {

    @Query("""
        SELECT r FROM TournamentTeamRegistration r
        JOIN FETCH r.team t
        WHERE r.tournament.id = :tournamentId
        ORDER BY r.registeredAt ASC
    """)
    List<TournamentTeamRegistration> findByTournamentIdWithTeam(@Param("tournamentId") Long tournamentId);

    Optional<TournamentTeamRegistration> findByTournamentIdAndTeamId(Long tournamentId, Long teamId);

    boolean existsByTournamentIdAndTeamId(Long tournamentId, Long teamId);

    long countByTournamentIdAndStatus(Long tournamentId, String status);
}

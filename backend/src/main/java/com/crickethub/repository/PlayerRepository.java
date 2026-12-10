package com.crickethub.repository;

import com.crickethub.entity.Player;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long>, JpaSpecificationExecutor<Player> {
    @Override
    @EntityGraph(attributePaths = {"currentTeam", "user"})
    Page<Player> findAll(Specification<Player> spec, Pageable pageable);

    Optional<Player> findByUserId(Long userId);
}

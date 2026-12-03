package com.crickethub.repository;

import com.crickethub.entity.PlayerRankingSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRankingSnapshotRepository extends JpaRepository<PlayerRankingSnapshot, Long> {
    List<PlayerRankingSnapshot> findByPlayerIdAndCategoryIgnoreCaseAndFormatIgnoreCaseOrderByRecordedAtAsc(
        Long playerId,
        String category,
        String format
    );
}

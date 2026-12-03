package com.crickethub.repository;

import com.crickethub.entity.BallDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BallDeliveryRepository extends JpaRepository<BallDelivery, Long> {
    List<BallDelivery> findByInningsIdOrderBySequenceNumberDesc(Long inningsId);
    List<BallDelivery> findByInningsIdOrderBySequenceNumberAsc(Long inningsId);
    Optional<BallDelivery> findTopByInningsIdOrderBySequenceNumberDesc(Long inningsId);
    boolean existsByInningsIdAndSequenceNumber(Long inningsId, Integer sequenceNumber);
}

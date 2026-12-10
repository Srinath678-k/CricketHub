package com.crickethub.repository;

import com.crickethub.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<Notification> findByUserIdAndCategoryIgnoreCaseOrderByCreatedAtDesc(Long userId, String category);

    List<Notification> findByUserIdAndCategoryIgnoreCaseOrderByCreatedAtDesc(Long userId, String category, Pageable pageable);

    long countByUserIdAndReadFalse(Long userId);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndEventKey(Long userId, String eventKey);

    @Query("SELECT n.user.id FROM Notification n WHERE n.eventKey = :eventKey AND n.user.id IN :userIds")
    Set<Long> findNotifiedUserIds(@Param("eventKey") String eventKey, @Param("userIds") Collection<Long> userIds);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.user.id = :userId AND n.read = false")
    int markAllReadByUserId(@Param("userId") Long userId);
}

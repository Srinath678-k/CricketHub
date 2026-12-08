package com.crickethub.repository;

import com.crickethub.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByPhone(String phone);

    Page<User> findByActiveTrue(Pageable pageable);

    List<User> findByActiveTrue();

    long countByCreatedAtAfter(Instant since);

    List<User> findAllByOrderByIdDesc();

    @Query("""
        SELECT u FROM User u
        WHERE LOWER(u.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
           OR (u.email IS NOT NULL AND LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')))
           OR LOWER(u.username) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY u.id DESC
    """)
    List<User> searchUsers(@Param("q") String q);

    @Query("""
        SELECT u FROM User u
        WHERE (u.phone IS NOT NULL AND u.phone = :identifier)
           OR (u.email IS NOT NULL AND LOWER(u.email) = LOWER(:identifier))
           OR LOWER(u.username) = LOWER(:identifier)
    """)
    List<User> findMatchingByIdentifier(@Param("identifier") String identifier);

    default Optional<User> findByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        return findMatchingByIdentifier(identifier.trim()).stream().findFirst();
    }
}

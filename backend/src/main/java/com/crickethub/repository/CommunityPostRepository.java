package com.crickethub.repository;

import com.crickethub.entity.CommunityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long> {
    Page<CommunityPost> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<CommunityPost> findByCategoryIgnoreCaseOrderByCreatedAtDesc(String category, Pageable pageable);

    Page<CommunityPost> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    @Query("SELECT DISTINCT p FROM CommunityPost p JOIN FETCH p.author LEFT JOIN FETCH p.likedBy WHERE p.id IN :ids")
    List<CommunityPost> findWithAuthorAndLikesByIdIn(@Param("ids") Collection<Long> ids);
}

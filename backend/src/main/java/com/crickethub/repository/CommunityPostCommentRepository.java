package com.crickethub.repository;

import com.crickethub.entity.CommunityPostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommunityPostCommentRepository extends JpaRepository<CommunityPostComment, Long> {
    @Query("SELECT c FROM CommunityPostComment c JOIN FETCH c.author WHERE c.post.id IN :postIds ORDER BY c.createdAt ASC")
    List<CommunityPostComment> findWithAuthorByPostIdIn(@Param("postIds") Collection<Long> postIds);
}

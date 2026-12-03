package com.crickethub.repository;

import com.crickethub.entity.CommunityPostComment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunityPostCommentRepository extends JpaRepository<CommunityPostComment, Long> {
}

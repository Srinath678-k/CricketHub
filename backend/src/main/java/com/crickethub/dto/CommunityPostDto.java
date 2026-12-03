package com.crickethub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CommunityPostDto(
    Long id,
    Long authorId,
    String authorName,
    String authorAvatarUrl,
    String authorRole,
    String category,
    String title,
    String content,
    Long relatedMatchId,
    Long relatedTeamId,
    Long relatedPlayerId,
    int likesCount,
    boolean likedByCurrentUser,
    int commentsCount,
    List<CommentDto> comments,
    Instant createdAt
) {
    public record CommentDto(
        Long id,
        Long authorId,
        String authorName,
        String authorAvatarUrl,
        String content,
        Instant createdAt
    ) {
    }

    public record CreatePostRequest(
        String category,
        @Size(max = 160)
        String title,
        @NotBlank(message = "Post content is required")
        @Size(max = 1500)
        String content,
        Long relatedMatchId,
        Long relatedTeamId,
        Long relatedPlayerId
    ) {
    }

    public record CreateCommentRequest(
        @NotBlank(message = "Comment text is required")
        @Size(max = 600)
        String content
    ) {
    }
}

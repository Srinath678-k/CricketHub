package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.CommunityPostDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.service.CommunityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/community/posts")
public class CommunityController {

    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<CommunityPostDto>>> getPosts(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) Long authorId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        Authentication authentication
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Community posts retrieved", communityService.getPosts(category, authorId, page, size, authentication))
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommunityPostDto>> createPost(
        Authentication authentication,
        @Valid @RequestBody CommunityPostDto.CreatePostRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Post published", communityService.createPost(request, authentication)));
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<ApiResponse<CommunityPostDto>> toggleLike(
        Authentication authentication,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Post reaction updated", communityService.toggleLike(id, authentication))
        );
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<ApiResponse<CommunityPostDto>> addComment(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody CommunityPostDto.CreateCommentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Comment added", communityService.addComment(id, request, authentication)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CommunityPostDto>> updatePost(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody CommunityPostDto.UpdatePostRequest request
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Post updated", communityService.updatePost(id, request, authentication))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePost(
        Authentication authentication,
        @PathVariable Long id
    ) {
        communityService.deletePost(id, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Post deleted", null));
    }

    @DeleteMapping("/{postId}/comments/{commentId}")
    public ResponseEntity<ApiResponse<CommunityPostDto>> deleteComment(
        Authentication authentication,
        @PathVariable Long postId,
        @PathVariable Long commentId
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Comment deleted", communityService.deleteComment(postId, commentId, authentication))
        );
    }
}

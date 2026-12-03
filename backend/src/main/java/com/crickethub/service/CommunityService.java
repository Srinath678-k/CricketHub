package com.crickethub.service;

import com.crickethub.dto.CommunityPostDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.entity.CommunityPost;
import com.crickethub.entity.CommunityPostComment;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.CommunityPostCommentRepository;
import com.crickethub.repository.CommunityPostRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CommunityService {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
        "GENERAL",
        "ACHIEVEMENT",
        "MATCH_RESULT",
        "CLUB_ANNOUNCEMENT"
    );

    private final CommunityPostRepository postRepository;
    private final CommunityPostCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;
    private final NotificationService notificationService;

    public CommunityService(
        CommunityPostRepository postRepository,
        CommunityPostCommentRepository commentRepository,
        UserRepository userRepository,
        AccessControlService accessControl,
        NotificationService notificationService
    ) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CommunityPostDto> getPosts(
        String category,
        Long authorId,
        int page,
        int size,
        Authentication authentication
    ) {
        User currentUser = resolveOptionalUser(authentication);
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<CommunityPost> result;

        if (authorId != null) {
            result = postRepository.findByAuthorIdOrderByCreatedAtDesc(authorId, pageable);
        } else if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            result = postRepository.findByCategoryIgnoreCaseOrderByCreatedAtDesc(category.trim(), pageable);
        } else {
            result = postRepository.findAllByOrderByCreatedAtDesc(pageable);
        }

        List<CommunityPostDto> items = result.getContent().stream()
            .map(post -> toDto(post, currentUser))
            .toList();

        return new PagedResponse<>(
            items,
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isLast()
        );
    }

    @Transactional
    public CommunityPostDto createPost(
        CommunityPostDto.CreatePostRequest req,
        Authentication authentication
    ) {
        User author = accessControl.requireCurrentUser(authentication);
        String cat = req.category() != null ? req.category().trim().toUpperCase(Locale.ENGLISH) : "GENERAL";
        if (!ALLOWED_CATEGORIES.contains(cat)) {
            cat = "GENERAL";
        }

        CommunityPost post = new CommunityPost();
        post.setAuthor(author);
        post.setCategory(cat);
        post.setTitle(req.title() != null && !req.title().isBlank() ? req.title().trim() : null);
        post.setContent(req.content().trim());
        post.setRelatedMatchId(req.relatedMatchId());
        post.setRelatedTeamId(req.relatedTeamId());
        post.setRelatedPlayerId(req.relatedPlayerId());

        CommunityPost saved = postRepository.save(post);
        return toDto(saved, author);
    }

    @Transactional
    public CommunityPostDto toggleLike(Long postId, Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        CommunityPost post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found with id: " + postId));

        boolean alreadyLiked = post.getLikedBy().stream().anyMatch(u -> u.getId().equals(user.getId()));
        if (alreadyLiked) {
            post.getLikedBy().removeIf(u -> u.getId().equals(user.getId()));
        } else {
            post.getLikedBy().add(user);
            if (!post.getAuthor().getId().equals(user.getId())) {
                notificationService.notifyUserIfAllowed(
                    post.getAuthor(),
                    NotificationType.COMMUNITY_INTERACTION,
                    user.getFullName() + " liked your post",
                    post.getTitle() != null ? post.getTitle() : truncate(post.getContent(), 90),
                    "/dashboard/feed",
                    post.getRelatedMatchId(),
                    post.getRelatedTeamId(),
                    post.getRelatedPlayerId(),
                    "POST_LIKE:" + post.getId() + ":USER:" + user.getId()
                );
            }
        }

        return toDto(postRepository.save(post), user);
    }

    @Transactional
    public CommunityPostDto addComment(
        Long postId,
        CommunityPostDto.CreateCommentRequest req,
        Authentication authentication
    ) {
        User user = accessControl.requireCurrentUser(authentication);
        CommunityPost post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found with id: " + postId));

        CommunityPostComment comment = new CommunityPostComment();
        comment.setPost(post);
        comment.setAuthor(user);
        comment.setContent(req.content().trim());
        CommunityPostComment savedComment = commentRepository.save(comment);
        post.getComments().add(savedComment);

        if (!post.getAuthor().getId().equals(user.getId())) {
            notificationService.notifyUserIfAllowed(
                post.getAuthor(),
                NotificationType.COMMUNITY_INTERACTION,
                user.getFullName() + " commented on your post",
                truncate(savedComment.getContent(), 100),
                "/dashboard/feed",
                post.getRelatedMatchId(),
                post.getRelatedTeamId(),
                post.getRelatedPlayerId(),
                "POST_COMMENT:" + savedComment.getId()
            );
        }

        return toDto(post, user);
    }

    @Transactional
    public void deletePost(Long postId, Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        CommunityPost post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found with id: " + postId));
        boolean isAdmin = user.getAccountRole() != null && "ADMIN".equalsIgnoreCase(user.getAccountRole().name());
        if (!isAdmin && !post.getAuthor().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only delete your own posts");
        }
        postRepository.delete(post);
    }

    private User resolveOptionalUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return null;
        return userRepository.findByIdentifier(authentication.getName()).orElse(null);
    }

    private CommunityPostDto toDto(CommunityPost post, User currentUser) {
        User author = post.getAuthor();
        boolean liked = currentUser != null && post.getLikedBy().stream()
            .anyMatch(u -> u.getId().equals(currentUser.getId()));
        List<CommunityPostDto.CommentDto> commentDtos = post.getComments().stream()
            .map(c -> new CommunityPostDto.CommentDto(
                c.getId(),
                c.getAuthor().getId(),
                c.getAuthor().getFullName(),
                c.getAuthor().getProfilePictureUrl(),
                c.getContent(),
                c.getCreatedAt()
            ))
            .toList();

        return new CommunityPostDto(
            post.getId(),
            author.getId(),
            author.getFullName(),
            author.getProfilePictureUrl(),
            author.getAccountRole() != null ? author.getAccountRole().name() : "PLAYER",
            post.getCategory(),
            post.getTitle(),
            post.getContent(),
            post.getRelatedMatchId(),
            post.getRelatedTeamId(),
            post.getRelatedPlayerId(),
            post.getLikedBy().size(),
            liked,
            commentDtos.size(),
            commentDtos,
            post.getCreatedAt()
        );
    }

    private String truncate(String text, int max) {
        if (text == null || text.length() <= max) return text;
        return text.substring(0, max - 1) + "…";
    }
}

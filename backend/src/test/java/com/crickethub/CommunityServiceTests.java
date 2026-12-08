package com.crickethub;

import com.crickethub.dto.CommunityPostDto;
import com.crickethub.entity.CommunityPost;
import com.crickethub.entity.CommunityPostComment;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.CommunityPostCommentRepository;
import com.crickethub.repository.CommunityPostRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.AccessControlService;
import com.crickethub.service.CommunityService;
import com.crickethub.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunityServiceTests {

    @Mock
    private CommunityPostRepository postRepository;

    @Mock
    private CommunityPostCommentRepository commentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccessControlService accessControl;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CommunityService communityService;

    private User makeUser(Long id, String name, Role role) {
        User u = new User();
        u.setId(id);
        u.setFullName(name);
        u.setAccountRole(role);
        return u;
    }

    @Test
    void createPostNormalizesCategoryAndSaves() {
        Authentication auth = mock(Authentication.class);
        User author = makeUser(1L, "Virat", Role.PLAYER);
        when(accessControl.requireCurrentUser(auth)).thenReturn(author);
        when(postRepository.save(any(CommunityPost.class))).thenAnswer(inv -> {
            CommunityPost p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        CommunityPostDto dto = communityService.createPost(
            new CommunityPostDto.CreatePostRequest("ACHIEVEMENT", "Scored 100", "Great knock today", null, null, null, null),
            auth
        );

        assertEquals(10L, dto.id());
        assertEquals("ACHIEVEMENT", dto.category());
        assertEquals("Virat", dto.authorName());
    }

    @Test
    void toggleLikeNotifiesAuthorAndTogglesOffOnSecondCall() {
        Authentication auth = mock(Authentication.class);
        User author = makeUser(1L, "Author", Role.PLAYER);
        User liker = makeUser(2L, "Liker", Role.PLAYER);
        CommunityPost post = new CommunityPost();
        post.setId(5L);
        post.setAuthor(author);
        post.setContent("Match recap");

        when(accessControl.requireCurrentUser(auth)).thenReturn(liker);
        when(postRepository.findById(5L)).thenReturn(Optional.of(post));
        when(postRepository.save(any(CommunityPost.class))).thenAnswer(inv -> inv.getArgument(0));

        CommunityPostDto liked = communityService.toggleLike(5L, auth);
        assertTrue(liked.likedByCurrentUser());
        assertEquals(1, liked.likesCount());
        verify(notificationService).notifyUserIfAllowed(
            eq(author),
            eq(NotificationType.COMMUNITY_INTERACTION),
            eq("Liker liked your post"),
            any(),
            eq("/dashboard/feed"),
            any(),
            any(),
            any(),
            eq("POST_LIKE:5:USER:2")
        );

        CommunityPostDto unliked = communityService.toggleLike(5L, auth);
        assertFalse(unliked.likedByCurrentUser());
        assertEquals(0, unliked.likesCount());
    }

    @Test
    void addCommentSavesAndNotifiesAuthor() {
        Authentication auth = mock(Authentication.class);
        User author = makeUser(1L, "Author", Role.PLAYER);
        User commenter = makeUser(3L, "Fan", Role.PLAYER);
        CommunityPost post = new CommunityPost();
        post.setId(7L);
        post.setAuthor(author);
        post.setContent("Club update");

        when(accessControl.requireCurrentUser(auth)).thenReturn(commenter);
        when(postRepository.findById(7L)).thenReturn(Optional.of(post));
        when(commentRepository.save(any(CommunityPostComment.class))).thenAnswer(inv -> {
            CommunityPostComment c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });

        CommunityPostDto dto = communityService.addComment(7L, new CommunityPostDto.CreateCommentRequest("Well played!"), auth);
        assertEquals(1, dto.commentsCount());
        verify(notificationService).notifyUserIfAllowed(
            eq(author),
            eq(NotificationType.COMMUNITY_INTERACTION),
            eq("Fan commented on your post"),
            eq("Well played!"),
            eq("/dashboard/feed"),
            any(),
            any(),
            any(),
            eq("POST_COMMENT:99")
        );
    }

    @Test
    void deletePostRejectsNonOwnerNonAdmin() {
        Authentication auth = mock(Authentication.class);
        User author = makeUser(1L, "Author", Role.PLAYER);
        User other = makeUser(2L, "Other", Role.PLAYER);
        CommunityPost post = new CommunityPost();
        post.setId(8L);
        post.setAuthor(author);
        post.setContent("Private");

        when(accessControl.requireCurrentUser(auth)).thenReturn(other);
        when(postRepository.findById(8L)).thenReturn(Optional.of(post));

        assertThrows(AccessDeniedException.class, () -> communityService.deletePost(8L, auth));
    }
}

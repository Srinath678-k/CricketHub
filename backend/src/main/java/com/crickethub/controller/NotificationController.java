package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.NotificationSummaryDto;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(NotificationService notificationService, UserRepository userRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationSummaryDto>>> getNotifications(
        Authentication authentication,
        @RequestParam(required = false) String category
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok(
                "Notifications retrieved successfully",
                notificationService.getUserNotifications(user.getId(), category)
            )
        );
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(Authentication authentication) {
        User user = resolveUser(authentication);
        long count = notificationService.getUnreadCount(user.getId());
        return ResponseEntity.ok(
            ApiResponse.ok("Unread count retrieved", Map.of("unreadCount", count))
        );
    }

    @RequestMapping(value = "/{id}/read", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<ApiResponse<NotificationSummaryDto>> markAsRead(
        Authentication authentication,
        @PathVariable Long id
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Notification marked as read", notificationService.markAsRead(user.getId(), id))
        );
    }

    @RequestMapping(value = "/read-all", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(Authentication authentication) {
        User user = resolveUser(authentication);
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read", null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
        Authentication authentication,
        @PathVariable Long id
    ) {
        User user = resolveUser(authentication);
        notificationService.deleteNotification(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted", null));
    }

    private User resolveUser(Authentication authentication) {
        String identifier = authentication.getName();
        return userRepository.findByIdentifier(identifier)
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}

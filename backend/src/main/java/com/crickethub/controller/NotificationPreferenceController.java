package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.NotificationPreferenceDto;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.NotificationPreferenceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notification-preferences")
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;
    private final UserRepository userRepository;

    public NotificationPreferenceController(
        NotificationPreferenceService preferenceService,
        UserRepository userRepository
    ) {
        this.preferenceService = preferenceService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<NotificationPreferenceDto>> getPreferences(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Notification preferences retrieved", preferenceService.getPreferences(user.getId()))
        );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<NotificationPreferenceDto>> updatePreferences(
        Authentication authentication,
        @Valid @RequestBody NotificationPreferenceDto request
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Notification preferences updated", preferenceService.updatePreferences(user.getId(), request))
        );
    }

    private User resolveUser(Authentication authentication) {
        return userRepository.findByIdentifier(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}

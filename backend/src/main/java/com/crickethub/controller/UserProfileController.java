package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.ChangePasswordRequest;
import com.crickethub.dto.PersonalizedFeedDto;
import com.crickethub.dto.UpdateUserProfileRequest;
import com.crickethub.dto.UserActivityDto;
import com.crickethub.dto.UserDashboardDto;
import com.crickethub.dto.UserPreferenceDto;
import com.crickethub.dto.UserProfileDto;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.UserActivityService;
import com.crickethub.service.UserDashboardService;
import com.crickethub.service.UserPreferenceService;
import com.crickethub.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/users/me")
public class UserProfileController {

    private final UserRepository userRepository;
    private final UserProfileService profileService;
    private final UserDashboardService dashboardService;
    private final UserPreferenceService preferenceService;
    private final UserActivityService activityService;

    public UserProfileController(
        UserRepository userRepository,
        UserProfileService profileService,
        UserDashboardService dashboardService,
        UserPreferenceService preferenceService,
        UserActivityService activityService
    ) {
        this.userRepository = userRepository;
        this.profileService = profileService;
        this.dashboardService = dashboardService;
        this.preferenceService = preferenceService;
        this.activityService = activityService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<UserProfileDto>> getMyProfile(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", profileService.getProfile(user.getId())));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<UserProfileDto>> updateMyProfile(
        Authentication authentication,
        @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", profileService.updateProfile(user.getId(), request)));
    }

    @PostMapping(value = "/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileDto>> uploadProfilePicture(
        Authentication authentication,
        @RequestParam("file") MultipartFile file
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Profile picture updated", profileService.uploadProfilePicture(user.getId(), file))
        );
    }

    @DeleteMapping("/profile-picture")
    public ResponseEntity<ApiResponse<UserProfileDto>> removeProfilePicture(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Profile picture removed", profileService.removeProfilePicture(user.getId()))
        );
    }

    @PostMapping(value = "/cover-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileDto>> uploadCoverImage(
        Authentication authentication,
        @RequestParam("file") MultipartFile file
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Cover image updated", profileService.uploadCoverImage(user.getId(), file))
        );
    }

    @DeleteMapping("/cover-image")
    public ResponseEntity<ApiResponse<UserProfileDto>> removeCoverImage(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Cover image removed", profileService.removeCoverImage(user.getId()))
        );
    }

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
        Authentication authentication,
        @Valid @RequestBody ChangePasswordRequest request
    ) {
        User user = resolveUser(authentication);
        profileService.changePassword(user.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully", null));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<UserDashboardDto>> getDashboard(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Dashboard loaded", dashboardService.getDashboard(user.getId())));
    }

    @GetMapping("/feed")
    public ResponseEntity<ApiResponse<PersonalizedFeedDto>> getFeed(
        Authentication authentication,
        @RequestParam(defaultValue = "ALL") String filter
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Feed loaded", dashboardService.getFeed(user.getId(), filter)));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<UserPreferenceDto>> getPreferences(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Preferences retrieved", preferenceService.getPreferences(user.getId())));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<UserPreferenceDto>> updatePreferences(
        Authentication authentication,
        @Valid @RequestBody UserPreferenceDto request
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(
            ApiResponse.ok("Preferences updated", preferenceService.updatePreferences(user.getId(), request))
        );
    }

    @GetMapping("/activity")
    public ResponseEntity<ApiResponse<List<UserActivityDto>>> getActivity(Authentication authentication) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Activity retrieved", activityService.getRecentActivity(user.getId())));
    }

    @PostMapping("/activity")
    public ResponseEntity<ApiResponse<UserActivityDto>> recordActivity(
        Authentication authentication,
        @Valid @RequestBody UserActivityDto.RecordActivityRequest request
    ) {
        User user = resolveUser(authentication);
        return ResponseEntity.ok(ApiResponse.ok("Activity recorded", activityService.recordActivity(user.getId(), request)));
    }

    @DeleteMapping("/activity")
    public ResponseEntity<ApiResponse<Void>> clearActivity(Authentication authentication) {
        User user = resolveUser(authentication);
        activityService.clearActivity(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Activity history cleared", null));
    }

    private User resolveUser(Authentication authentication) {
        return userRepository.findByIdentifier(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}

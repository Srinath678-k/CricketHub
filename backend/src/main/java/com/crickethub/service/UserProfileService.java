package com.crickethub.service;

import com.crickethub.dto.ChangePasswordRequest;
import com.crickethub.dto.UpdateUserProfileRequest;
import com.crickethub.dto.UserProfileDto;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public UserProfileService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        FileStorageService fileStorageService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(Long userId) {
        return toDto(findUser(userId));
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateUserProfileRequest req) {
        User user = findUser(userId);
        String normalizedUsername = req.username().trim();
        if (!normalizedUsername.equalsIgnoreCase(user.getUsername())
            && userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        user.setFullName(req.fullName().trim());
        user.setUsername(normalizedUsername);
        user.setDateOfBirth(req.dateOfBirth());
        user.setCountry(req.country() != null ? req.country().trim() : null);
        user.setFavoriteFormat(
            req.favoriteFormat() != null && !req.favoriteFormat().isBlank()
                ? req.favoriteFormat().trim()
                : user.getFavoriteFormat()
        );
        user.setBio(req.bio() != null ? req.bio().trim() : null);
        return toDto(userRepository.save(user));
    }

    @Transactional
    public UserProfileDto uploadProfilePicture(Long userId, MultipartFile file) {
        String storedUrl = fileStorageService.storeImage(file, "profiles");
        User user = findUser(userId);
        String previous = user.getProfilePictureUrl();
        user.setProfilePictureUrl(storedUrl);
        User saved = userRepository.save(user);
        fileStorageService.deleteLocalUpload(previous);
        return toDto(saved);
    }

    @Transactional
    public UserProfileDto removeProfilePicture(Long userId) {
        User user = findUser(userId);
        String previous = user.getProfilePictureUrl();
        user.setProfilePictureUrl(null);
        User saved = userRepository.save(user);
        fileStorageService.deleteLocalUpload(previous);
        return toDto(saved);
    }

    @Transactional
    public UserProfileDto uploadCoverImage(Long userId, MultipartFile file) {
        String storedUrl = fileStorageService.storeImage(file, "covers");
        User user = findUser(userId);
        String previous = user.getProfileCoverUrl();
        user.setProfileCoverUrl(storedUrl);
        User saved = userRepository.save(user);
        fileStorageService.deleteLocalUpload(previous);
        return toDto(saved);
    }

    @Transactional
    public UserProfileDto removeCoverImage(Long userId) {
        User user = findUser(userId);
        String previous = user.getProfileCoverUrl();
        user.setProfileCoverUrl(null);
        User saved = userRepository.save(user);
        fileStorageService.deleteLocalUpload(previous);
        return toDto(saved);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = findUser(userId);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new IllegalArgumentException("New password and confirmation do not match");
        }
        if (req.currentPassword().equals(req.newPassword())) {
            throw new IllegalArgumentException("New password must be different from current password");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    public UserProfileDto toDto(User user) {
        return new UserProfileDto(
            user.getId(),
            user.getFullName(),
            user.getUsername(),
            user.getEmail(),
            user.getPhone(),
            user.getProfilePictureUrl(),
            user.getProfileCoverUrl(),
            user.getDateOfBirth(),
            user.getCountry(),
            user.getFavoriteFormat(),
            user.getBio(),
            user.getAccountRole().name(),
            user.getCreatedAt()
        );
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }
}

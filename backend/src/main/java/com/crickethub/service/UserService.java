package com.crickethub.service;

import com.crickethub.dto.UserSummaryDto;
import com.crickethub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserSummaryDto> getAllUsers() {
        return userRepository.findAll().stream()
            .map(u -> new UserSummaryDto(
                u.getId(),
                u.getFullName(),
                u.getUsername(),
                u.getEmail(),
                u.getLocation(),
                u.getAccountRole().name(),
                u.isActive(),
                u.getProfilePictureUrl()
            ))
            .toList();
    }
}

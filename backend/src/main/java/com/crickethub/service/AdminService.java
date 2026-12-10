package com.crickethub.service;

import com.crickethub.dto.AdminOverviewDto;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;

    public AdminService(
        UserRepository userRepository,
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        MatchRepository matchRepository,
        TournamentRepository tournamentRepository
    ) {
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.matchRepository = matchRepository;
        this.tournamentRepository = tournamentRepository;
    }

    @Transactional(readOnly = true)
    public AdminOverviewDto getOverview() {
        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        long usersLast7 = userRepository.countByCreatedAtAfter(sevenDaysAgo);
        long matchesLast7 = matchRepository.countByCreatedAtAfter(sevenDaysAgo);
        long activeMatches = matchRepository.countByStatusIgnoreCase("LIVE");

        return new AdminOverviewDto(
            userRepository.count(),
            teamRepository.count(),
            playerRepository.count(),
            matchRepository.count(),
            tournamentRepository.count(),
            activeMatches,
            usersLast7,
            matchesLast7
        );
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getUsers(String search) {
        String q = search != null ? search.trim() : "";
        List<User> matched = q.isEmpty()
            ? userRepository.findAllByOrderByIdDesc()
            : userRepository.searchUsers(q);
        return matched.stream()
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

    @Transactional
    public UserSummaryDto updateUserStatus(Long userId, boolean active) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        user.setActive(active);
        User saved = userRepository.save(user);
        return new UserSummaryDto(
            saved.getId(),
            saved.getFullName(),
            saved.getUsername(),
            saved.getEmail(),
            saved.getLocation(),
            saved.getAccountRole().name(),
            saved.isActive(),
            saved.getProfilePictureUrl()
        );
    }

    @Transactional
    public UserSummaryDto updateUserRole(Long userId, String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        Role role;
        try {
            role = Role.valueOf(roleName.trim().toUpperCase(Locale.ENGLISH));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid role: " + roleName);
        }
        user.setAccountRole(role);
        User saved = userRepository.save(user);
        return new UserSummaryDto(
            saved.getId(),
            saved.getFullName(),
            saved.getUsername(),
            saved.getEmail(),
            saved.getLocation(),
            saved.getAccountRole().name(),
            saved.isActive(),
            saved.getProfilePictureUrl()
        );
    }
}

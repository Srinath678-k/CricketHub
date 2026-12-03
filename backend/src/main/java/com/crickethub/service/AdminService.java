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
        long usersLast7 = userRepository.findAll().stream()
            .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().isAfter(sevenDaysAgo))
            .count();
        long matchesLast7 = matchRepository.findAll().stream()
            .filter(m -> m.getCreatedAt() != null && m.getCreatedAt().isAfter(sevenDaysAgo))
            .count();
        long activeMatches = matchRepository.findByStatusIgnoreCase("LIVE").size();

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
        String q = search != null ? search.trim().toLowerCase(Locale.ENGLISH) : "";
        return userRepository.findAll().stream()
            .filter(u -> q.isEmpty()
                || u.getFullName().toLowerCase(Locale.ENGLISH).contains(q)
                || u.getEmail().toLowerCase(Locale.ENGLISH).contains(q)
                || u.getUsername().toLowerCase(Locale.ENGLISH).contains(q))
            .map(u -> new UserSummaryDto(
                u.getId(),
                u.getFullName(),
                u.getUsername(),
                u.getEmail(),
                u.getLocation(),
                u.getAccountRole().name(),
                u.isActive()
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
            saved.isActive()
        );
    }

    @Transactional
    public UserSummaryDto updateUserRole(Long userId, String roleName) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        Role role = Role.valueOf(roleName.trim().toUpperCase(Locale.ENGLISH));
        user.setAccountRole(role);
        User saved = userRepository.save(user);
        return new UserSummaryDto(
            saved.getId(),
            saved.getFullName(),
            saved.getUsername(),
            saved.getEmail(),
            saved.getLocation(),
            saved.getAccountRole().name(),
            saved.isActive()
        );
    }
}

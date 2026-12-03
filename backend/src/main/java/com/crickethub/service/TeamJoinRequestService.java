package com.crickethub.service;

import com.crickethub.dto.TeamJoinRequestDto;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.TeamJoinRequest;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamJoinRequestRepository;
import com.crickethub.repository.TeamRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeamJoinRequestService {

    private final TeamJoinRequestRepository joinRequestRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final AccessControlService accessControl;
    private final NotificationService notificationService;

    public TeamJoinRequestService(
        TeamJoinRequestRepository joinRequestRepository,
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        AccessControlService accessControl,
        NotificationService notificationService
    ) {
        this.joinRequestRepository = joinRequestRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.accessControl = accessControl;
        this.notificationService = notificationService;
    }

    @Transactional
    public TeamJoinRequestDto submitJoinRequest(
        Long teamId,
        TeamJoinRequestDto.CreateJoinRequest req,
        Authentication authentication
    ) {
        User user = accessControl.requireCurrentUser(authentication);
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));

        if (team.getSquadPlayers().size() >= team.getMaxCapacity()) {
            throw new IllegalArgumentException("This team has reached its maximum squad capacity");
        }

        Player playerProfile = user.getPlayerProfile();
        if (playerProfile != null && playerProfile.getCurrentTeam() != null
            && playerProfile.getCurrentTeam().getId().equals(teamId)) {
            throw new IllegalArgumentException("You are already a member of this team");
        }

        if (joinRequestRepository.existsByTeamIdAndUserIdAndStatusIgnoreCase(teamId, user.getId(), "PENDING")) {
            throw new DuplicateResourceException("request", "You already have a pending join request for this team");
        }

        TeamJoinRequest jr = new TeamJoinRequest();
        jr.setTeam(team);
        jr.setUser(user);
        jr.setPlayer(playerProfile);
        jr.setPreferredRole(
            req != null && req.preferredRole() != null && !req.preferredRole().isBlank()
                ? req.preferredRole().trim()
                : (playerProfile != null ? playerProfile.getPlayingRole() : "All-rounder")
        );
        jr.setMessage(req != null && req.message() != null ? req.message().trim() : null);
        jr.setStatus("PENDING");

        TeamJoinRequest saved = joinRequestRepository.save(jr);

        if (team.getCaptain() != null) {
            notificationService.notifyUserIfAllowed(
                team.getCaptain(),
                NotificationType.FAVORITE_TEAM_UPDATE,
                "New Join Request: " + user.getFullName(),
                user.getFullName() + " requested to join " + team.getName() + ".",
                "/teams/" + team.getId(),
                null,
                team.getId(),
                playerProfile != null ? playerProfile.getId() : null,
                "JOIN_REQ:" + saved.getId()
            );
        }

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TeamJoinRequestDto> getTeamJoinRequests(Long teamId, Authentication authentication) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        accessControl.assertTeamCaptainOrAdmin(team, authentication);
        return joinRequestRepository.findByTeamIdOrderByCreatedAtDesc(teamId)
            .stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public TeamJoinRequestDto approveJoinRequest(Long requestId, Authentication authentication) {
        TeamJoinRequest jr = joinRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Join request not found with id: " + requestId));
        Team team = jr.getTeam();
        accessControl.assertTeamCaptainOrAdmin(team, authentication);

        if (!"PENDING".equalsIgnoreCase(jr.getStatus())) {
            throw new IllegalArgumentException("Only pending join requests can be approved");
        }
        if (team.getSquadPlayers().size() >= team.getMaxCapacity()) {
            throw new IllegalArgumentException("Team has reached maximum capacity (" + team.getMaxCapacity() + ")");
        }

        User requester = jr.getUser();
        Player player = jr.getPlayer() != null ? jr.getPlayer() : requester.getPlayerProfile();
        if (player == null) {
            player = new Player();
            player.setUser(requester);
            player.setFullName(requester.getFullName());
            player.setNationality(requester.getCountry() != null ? requester.getCountry() : "India");
            player.setPlayingRole(jr.getPreferredRole() != null ? jr.getPreferredRole() : "All-rounder");
            player.setActive(true);
        }
        player.setCurrentTeam(team);
        Player savedPlayer = playerRepository.save(player);
        team.getPlayers().add(savedPlayer);
        teamRepository.save(team);

        jr.setPlayer(savedPlayer);
        jr.setStatus("APPROVED");
        TeamJoinRequest saved = joinRequestRepository.save(jr);

        notificationService.notifyUserIfAllowed(
            requester,
            NotificationType.FAVORITE_TEAM_UPDATE,
            "Join Request Approved: " + team.getName(),
            "You have been added to the " + team.getName() + " squad.",
            "/teams/" + team.getId(),
            null,
            team.getId(),
            savedPlayer.getId(),
            "JOIN_APPROVED:" + saved.getId()
        );

        return toDto(saved);
    }

    @Transactional
    public TeamJoinRequestDto rejectJoinRequest(Long requestId, Authentication authentication) {
        TeamJoinRequest jr = joinRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Join request not found with id: " + requestId));
        accessControl.assertTeamCaptainOrAdmin(jr.getTeam(), authentication);

        if (!"PENDING".equalsIgnoreCase(jr.getStatus())) {
            throw new IllegalArgumentException("Only pending join requests can be rejected");
        }

        jr.setStatus("REJECTED");
        TeamJoinRequest saved = joinRequestRepository.save(jr);

        notificationService.notifyUserIfAllowed(
            jr.getUser(),
            NotificationType.FAVORITE_TEAM_UPDATE,
            "Join Request Declined: " + jr.getTeam().getName(),
            "Your request to join " + jr.getTeam().getName() + " was declined.",
            "/teams/" + jr.getTeam().getId(),
            null,
            jr.getTeam().getId(),
            null,
            "JOIN_REJECTED:" + saved.getId()
        );

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TeamJoinRequestDto> getMyJoinRequests(Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        return joinRequestRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
            .stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public void cancelJoinRequest(Long requestId, Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        TeamJoinRequest jr = joinRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Join request not found with id: " + requestId));
        if (!jr.getUser().getId().equals(user.getId()) && !accessControl.isAdmin(user)) {
            throw new AccessDeniedException("You can only cancel your own join request");
        }
        joinRequestRepository.delete(jr);
    }

    private TeamJoinRequestDto toDto(TeamJoinRequest jr) {
        return new TeamJoinRequestDto(
            jr.getId(),
            jr.getTeam().getId(),
            jr.getTeam().getName(),
            jr.getUser().getId(),
            jr.getUser().getFullName(),
            jr.getUser().getUsername(),
            jr.getPlayer() != null ? jr.getPlayer().getId() : null,
            jr.getPreferredRole(),
            jr.getMessage(),
            jr.getStatus(),
            jr.getCreatedAt()
        );
    }
}

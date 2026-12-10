package com.crickethub.service;

import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerRequest;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final TeamRepository teamRepository;
    private final AccessControlService accessControl;

    public PlayerService(
        PlayerRepository playerRepository,
        TeamRepository teamRepository,
        AccessControlService accessControl
    ) {
        this.playerRepository = playerRepository;
        this.teamRepository = teamRepository;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public PagedResponse<PlayerSummaryDto> getPlayers(
        String search,
        String nationality,
        String role,
        Long teamId,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<Player> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("fullName")), pattern));
            }
            if (nationality != null && !nationality.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("nationality")), nationality.trim().toLowerCase()));
            }
            if (role != null && !role.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("playingRole")), role.trim().toLowerCase()));
            }
            if (teamId != null) {
                predicates.add(cb.equal(root.get("currentTeam").get("id"), teamId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<PlayerSummaryDto> pageData = playerRepository.findAll(spec, pageable).map(this::toDto);
        return PagedResponse.from(pageData);
    }

    @Transactional(readOnly = true)
    public PlayerSummaryDto getPlayerById(Long id) {
        Player player = playerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + id));
        return toDto(player);
    }

    @Transactional(readOnly = true)
    public PlayerSummaryDto getMyPlayerProfile(Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        return playerRepository.findByUserId(user.getId())
            .map(this::toDto)
            .orElse(null);
    }

    @Transactional
    public PlayerSummaryDto upsertMyPlayerProfile(PlayerRequest req, Authentication authentication) {
        User user = accessControl.requireCurrentUser(authentication);
        Player player = playerRepository.findByUserId(user.getId()).orElseGet(() -> {
            Player created = new Player();
            created.setUser(user);
            return created;
        });
        if (req.currentTeamId() != null) {
            Long existingTeamId = player.getCurrentTeam() != null ? player.getCurrentTeam().getId() : null;
            if (!req.currentTeamId().equals(existingTeamId)) {
                throw new AccessDeniedException(
                    "Players cannot join or switch teams directly. Submit a team join request for captain approval."
                );
            }
        }
        applyRequest(player, req);
        return toDto(playerRepository.save(player));
    }

    @Transactional
    public PlayerSummaryDto createPlayer(PlayerRequest req) {
        Player player = new Player();
        applyRequest(player, req);
        return toDto(playerRepository.save(player));
    }

    @Transactional
    public PlayerSummaryDto updatePlayer(Long id, PlayerRequest req) {
        return updatePlayer(id, req, null);
    }

    @Transactional
    public PlayerSummaryDto updatePlayer(Long id, PlayerRequest req, Authentication authentication) {
        Player player = playerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + id));
        if (authentication != null) {
            accessControl.assertPlayerOwnerOrAdmin(player, authentication);
        }
        applyRequest(player, req);
        return toDto(playerRepository.save(player));
    }

    @Transactional
    public void deletePlayer(Long id) {
        if (!playerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Player not found with id: " + id);
        }
        playerRepository.deleteById(id);
    }

    private void applyRequest(Player player, PlayerRequest req) {
        player.setFullName(req.fullName().trim());
        player.setAvatarUrl(req.profileImageUrl());
        player.setDateOfBirth(req.dateOfBirth());
        player.setNationality(req.nationality());
        player.setBattingStyle(req.battingStyle());
        player.setBowlingStyle(req.bowlingStyle());
        player.setPlayingRole(req.playingRole().trim());
        player.setJerseyNumber(req.jerseyNumber());
        player.setActive(req.active() == null || req.active());
        player.setBio(req.bio());

        if (req.currentTeamId() != null) {
            Team team = teamRepository.findById(req.currentTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + req.currentTeamId()));
            player.setCurrentTeam(team);
        } else {
            player.setCurrentTeam(null);
        }
    }

    public PlayerSummaryDto toDto(Player p) {
        return new PlayerSummaryDto(
            p.getId(),
            p.getFullName(),
            p.getAvatarUrl(),
            p.getDateOfBirth(),
            p.getNationality(),
            p.getBattingStyle(),
            p.getBowlingStyle(),
            p.getPlayingRole(),
            p.getJerseyNumber(),
            p.getCurrentTeam() != null ? p.getCurrentTeam().getId() : null,
            p.getCurrentTeam() != null ? p.getCurrentTeam().getName() : null,
            p.isActive(),
            p.getBio()
        );
    }
}

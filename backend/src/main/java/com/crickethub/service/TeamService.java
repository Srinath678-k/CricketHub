package com.crickethub.service;

import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final PlayerService playerService;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;

    public TeamService(
        TeamRepository teamRepository,
        PlayerService playerService,
        UserRepository userRepository,
        AccessControlService accessControl
    ) {
        this.teamRepository = teamRepository;
        this.playerService = playerService;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public PagedResponse<TeamSummaryDto> getTeams(
        String search,
        String country,
        String format,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<Team> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("location")), pattern)
                ));
            }
            if (country != null && !country.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("country")), country.trim().toLowerCase()));
            }
            if (format != null && !format.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("format")), format.trim().toLowerCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<TeamSummaryDto> pageData = teamRepository.findAll(spec, pageable).map(t -> toDto(t, false));
        return PagedResponse.from(pageData);
    }

    @Transactional(readOnly = true)
    public TeamSummaryDto getTeamById(Long id) {
        Team team = teamRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + id));
        return toDto(team, true);
    }

    @Transactional
    public TeamSummaryDto createTeam(TeamRequest req) {
        return createTeam(req, null);
    }

    @Transactional
    public TeamSummaryDto createTeam(TeamRequest req, Authentication authentication) {
        if (teamRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new DuplicateResourceException("name", "A team with this name already exists");
        }
        Team team = new Team();
        applyRequest(team, req);
        User creator = accessControl.resolveOptionalUser(authentication);
        if (creator != null) {
            team.setCaptain(creator);
            if (team.getCaptainName() == null || team.getCaptainName().isBlank()) {
                team.setCaptainName(creator.getFullName());
            }
            if (creator.getAccountRole() == Role.PLAYER) {
                creator.setAccountRole(Role.CAPTAIN);
                userRepository.save(creator);
            }
        }
        return toDto(teamRepository.save(team), true);
    }

    @Transactional
    public TeamSummaryDto updateTeam(Long id, TeamRequest req) {
        return updateTeam(id, req, null);
    }

    @Transactional
    public TeamSummaryDto updateTeam(Long id, TeamRequest req, Authentication authentication) {
        Team team = teamRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        if (!team.getName().equalsIgnoreCase(req.name().trim())
            && teamRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new DuplicateResourceException("name", "A team with this name already exists");
        }
        applyRequest(team, req);
        return toDto(teamRepository.save(team), true);
    }

    @Transactional
    public void deleteTeam(Long id) {
        deleteTeam(id, null);
    }

    @Transactional
    public void deleteTeam(Long id, Authentication authentication) {
        Team team = teamRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        teamRepository.delete(team);
    }

    private void applyRequest(Team team, TeamRequest req) {
        team.setName(req.name().trim());
        team.setShortCode(req.shortCode().trim().toUpperCase());
        team.setLogoUrl(req.logoUrl());
        team.setCountry(req.country());
        team.setLocation(req.location().trim());
        team.setCoachName(req.coachName());
        team.setCaptainName(req.captainName());
        team.setHomeGround(req.homeGround());
        team.setFormat(req.format().trim());
        team.setCategory(req.category());
        team.setMaxCapacity(req.maxCapacity() != null ? req.maxCapacity() : 18);
        team.setDescription(req.description());
    }

    public TeamSummaryDto toDto(Team t, boolean includePlayers) {
        List<PlayerSummaryDto> squad = includePlayers
            ? t.getSquadPlayers().stream().map(playerService::toDto).toList()
            : List.of();

        return new TeamSummaryDto(
            t.getId(),
            t.getName(),
            t.getShortCode(),
            t.getLogoUrl(),
            t.getCountry(),
            t.getLocation(),
            t.getCoachName(),
            t.getCaptainName() != null ? t.getCaptainName() : (t.getCaptain() != null ? t.getCaptain().getFullName() : null),
            t.getCaptain() != null ? t.getCaptain().getId() : null,
            t.getHomeGround(),
            t.getFormat(),
            t.getCategory(),
            t.getMaxCapacity(),
            t.getDescription(),
            squad
        );
    }
}

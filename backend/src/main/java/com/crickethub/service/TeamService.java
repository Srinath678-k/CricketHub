package com.crickethub.service;

import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.PlayerSummaryDto;
import com.crickethub.dto.TeamRequest;
import com.crickethub.dto.TeamSquadDtos.LeadershipRequest;
import com.crickethub.dto.TeamSquadDtos.SquadMemberRequest;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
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
import java.util.Comparator;
import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final PlayerService playerService;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;

    public TeamService(
        TeamRepository teamRepository,
        PlayerService playerService,
        PlayerRepository playerRepository,
        MatchRepository matchRepository,
        UserRepository userRepository,
        AccessControlService accessControl
    ) {
        this.teamRepository = teamRepository;
        this.playerService = playerService;
        this.playerRepository = playerRepository;
        this.matchRepository = matchRepository;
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
        return getTeams(search, country, format, null, page, size, sortBy, sortDir);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TeamSummaryDto> getTeams(
        String search,
        String country,
        String format,
        Boolean activeOnly,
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
                    cb.like(cb.lower(root.get("shortCode")), pattern),
                    cb.like(cb.lower(root.get("location")), pattern)
                ));
            }
            if (country != null && !country.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("country")), country.trim().toLowerCase()));
            }
            if (format != null && !format.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("format")), format.trim().toLowerCase()));
            }
            if (activeOnly != null) {
                predicates.add(cb.equal(root.get("active"), activeOnly));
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
    public TeamSummaryDto setTeamStatus(Long id, boolean active) {
        return setTeamStatus(id, active, null);
    }

    @Transactional
    public TeamSummaryDto setTeamStatus(Long id, boolean active, Authentication authentication) {
        Team team = teamRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        team.setActive(active);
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
        if (matchRepository.existsByTeam1IdOrTeam2Id(id, id) || !team.getTournaments().isEmpty()) {
            throw new IllegalArgumentException(
                "Cannot delete team associated with historical matches or tournaments; deactivate the team instead."
            );
        }
        teamRepository.delete(team);
    }

    @Transactional(readOnly = true)
    public List<PlayerSummaryDto> getSquad(Long teamId, String search, String role) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        String q = (search != null && !search.isBlank()) ? search.trim().toLowerCase() : null;
        String r = (role != null && !role.isBlank()) ? role.trim().toLowerCase() : null;

        return team.getSquadPlayers().stream()
            .filter(p -> q == null || (p.getFullName() != null && p.getFullName().toLowerCase().contains(q)))
            .filter(p -> r == null || (p.getPlayingRole() != null && p.getPlayingRole().toLowerCase().equals(r)))
            .sorted(Comparator.comparing(Player::getFullName, String.CASE_INSENSITIVE_ORDER))
            .map(playerService::toDto)
            .toList();
    }

    @Transactional
    public TeamSummaryDto addSquadMember(Long teamId, SquadMemberRequest req, Authentication authentication) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        if (!team.isActive()) {
            throw new IllegalArgumentException("Cannot add players to an inactive team");
        }
        Player player = playerRepository.findById(req.playerId())
            .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + req.playerId()));

        if (player.getCurrentTeam() != null && player.getCurrentTeam().getId().equals(teamId)) {
            throw new DuplicateResourceException("playerId", "Player is already a member of this squad");
        }
        if (team.getSquadPlayers().size() >= team.getMaxCapacity()) {
            throw new IllegalArgumentException("Team squad has reached maximum capacity (" + team.getMaxCapacity() + ")");
        }

        if (req.playingRole() != null && !req.playingRole().isBlank()) {
            player.setPlayingRole(req.playingRole().trim());
        }
        player.setCurrentTeam(team);
        playerRepository.save(player);
        team.getSquadPlayers().add(player);
        team.getPlayers().add(player);
        return toDto(teamRepository.save(team), true);
    }

    @Transactional
    public TeamSummaryDto removeSquadMember(Long teamId, Long playerId, Authentication authentication) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        Player player = playerRepository.findById(playerId)
            .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + playerId));

        if (player.getCurrentTeam() == null || !player.getCurrentTeam().getId().equals(teamId)) {
            throw new IllegalArgumentException("Player is not currently in this team squad");
        }

        // Preserve historical match & innings records; only clear active squad link
        player.setCurrentTeam(null);
        playerRepository.save(player);
        team.getSquadPlayers().removeIf(p -> p.getId().equals(playerId));
        team.getPlayers().removeIf(p -> p.getId().equals(playerId));

        if (team.getCaptainPlayer() != null && team.getCaptainPlayer().getId().equals(playerId)) {
            team.setCaptainPlayer(null);
        }
        if (team.getViceCaptainPlayer() != null && team.getViceCaptainPlayer().getId().equals(playerId)) {
            team.setViceCaptainPlayer(null);
        }
        return toDto(teamRepository.save(team), true);
    }

    @Transactional
    public TeamSummaryDto assignLeadership(Long teamId, LeadershipRequest req, Authentication authentication) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        if (req.captainPlayerId() != null && req.captainPlayerId().equals(req.viceCaptainPlayerId())) {
            throw new IllegalArgumentException("Captain and vice-captain cannot be the same player");
        }

        if (req.captainPlayerId() != null) {
            Player captain = playerRepository.findById(req.captainPlayerId())
                .orElseThrow(() -> new ResourceNotFoundException("Captain player not found with id: " + req.captainPlayerId()));
            if (captain.getCurrentTeam() == null || !captain.getCurrentTeam().getId().equals(teamId)) {
                throw new IllegalArgumentException("Captain must belong to this team squad");
            }
            team.setCaptainPlayer(captain);
            team.setCaptainName(captain.getFullName());
        } else {
            team.setCaptainPlayer(null);
        }

        if (req.viceCaptainPlayerId() != null) {
            Player viceCaptain = playerRepository.findById(req.viceCaptainPlayerId())
                .orElseThrow(() -> new ResourceNotFoundException("Vice-captain player not found with id: " + req.viceCaptainPlayerId()));
            if (viceCaptain.getCurrentTeam() == null || !viceCaptain.getCurrentTeam().getId().equals(teamId)) {
                throw new IllegalArgumentException("Vice-captain must belong to this team squad");
            }
            team.setViceCaptainPlayer(viceCaptain);
        } else {
            team.setViceCaptainPlayer(null);
        }

        return toDto(teamRepository.save(team), true);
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
            t.getCaptainName() != null ? t.getCaptainName()
                : (t.getCaptainPlayer() != null ? t.getCaptainPlayer().getFullName()
                : (t.getCaptain() != null ? t.getCaptain().getFullName() : null)),
            t.getCaptain() != null ? t.getCaptain().getId() : null,
            t.getCaptainPlayer() != null ? t.getCaptainPlayer().getId() : null,
            t.getViceCaptainPlayer() != null ? t.getViceCaptainPlayer().getId() : null,
            t.getViceCaptainPlayer() != null ? t.getViceCaptainPlayer().getFullName() : null,
            t.getHomeGround(),
            t.getFormat(),
            t.getCategory(),
            t.getMaxCapacity(),
            t.getDescription(),
            t.isActive(),
            squad
        );
    }
}

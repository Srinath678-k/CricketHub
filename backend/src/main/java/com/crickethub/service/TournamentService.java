package com.crickethub.service;

import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.dto.TournamentManagementDtos.TeamRegistrationDto;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.dto.TournamentSummaryDto;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.TournamentTeamRegistration;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.TournamentTeamRegistrationRepository;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final TournamentTeamRegistrationRepository registrationRepository;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;

    public TournamentService(
        TournamentRepository tournamentRepository,
        TeamRepository teamRepository,
        TournamentTeamRegistrationRepository registrationRepository,
        TeamService teamService,
        NotificationService notificationService,
        UserRepository userRepository,
        AccessControlService accessControl
    ) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.registrationRepository = registrationRepository;
        this.teamService = teamService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
    }

    @Transactional(readOnly = true)
    public PagedResponse<TournamentSummaryDto> getTournaments(
        String search,
        String format,
        String status,
        String season,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<Tournament> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("location")), pattern)
                ));
            }
            if (format != null && !format.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("format")), format.trim().toLowerCase()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("status")), status.trim().toLowerCase()));
            }
            if (season != null && !season.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("season")), season.trim().toLowerCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<TournamentSummaryDto> pageData = tournamentRepository.findAll(spec, pageable).map(t -> toDto(t, false));
        return PagedResponse.from(pageData);
    }

    @Transactional(readOnly = true)
    public TournamentSummaryDto getTournamentById(Long id) {
        Tournament tournament = tournamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + id));
        return toDto(tournament, true);
    }

    @Transactional
    public TournamentSummaryDto createTournament(TournamentRequest req) {
        return createTournament(req, null);
    }

    @Transactional
    public TournamentSummaryDto createTournament(TournamentRequest req, Authentication authentication) {
        Tournament tournament = new Tournament();
        applyRequest(tournament, req);
        User creator = accessControl.resolveOptionalUser(authentication);
        if (creator != null) {
            tournament.setOrganizer(creator);
            if (creator.getAccountRole() == Role.PLAYER) {
                creator.setAccountRole(Role.ORGANIZER);
                userRepository.save(creator);
            }
        }
        Tournament saved = tournamentRepository.save(tournament);
        notificationService.notifyTournamentUpdate(
            saved,
            "New Tournament: " + saved.getName(),
            saved.getName() + " (" + saved.getFormat() + ") has been announced at " + saved.getLocation() + ".",
            "TOURNAMENT_CREATED:" + saved.getId()
        );
        return toDto(saved, true);
    }

    @Transactional
    public TournamentSummaryDto updateTournament(Long id, TournamentRequest req) {
        return updateTournament(id, req, null);
    }

    @Transactional
    public TournamentSummaryDto updateTournament(Long id, TournamentRequest req, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        applyRequest(tournament, req);
        Tournament saved = tournamentRepository.save(tournament);
        notificationService.notifyTournamentUpdate(
            saved,
            "Tournament Updated: " + saved.getName(),
            "Schedule or details updated for " + saved.getName() + " (" + saved.getStatus() + ").",
            "TOURNAMENT_UPDATED:" + saved.getId() + ":" + System.currentTimeMillis()
        );
        return toDto(saved, true);
    }

    @Transactional
    public void deleteTournament(Long id) {
        deleteTournament(id, null);
    }

    @Transactional
    public void deleteTournament(Long id, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        if (!tournament.getMatches().isEmpty()) {
            throw new IllegalArgumentException(
                "Cannot delete tournament with scheduled or completed matches; archive it instead."
            );
        }
        tournamentRepository.delete(tournament);
    }

    @Transactional
    public TournamentSummaryDto setTournamentStatus(Long id, String status) {
        return setTournamentStatus(id, status, null);
    }

    @Transactional
    public TournamentSummaryDto setTournamentStatus(Long id, String status, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + id));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        String normalized = status.trim().toUpperCase();
        if (!Set.of("UPCOMING", "ONGOING", "COMPLETED", "ARCHIVED", "CANCELLED").contains(normalized)) {
            throw new IllegalArgumentException("Unsupported tournament status: " + status);
        }
        tournament.setStatus(normalized);
        return toDto(tournamentRepository.save(tournament), true);
    }

    @Transactional(readOnly = true)
    public List<TeamRegistrationDto> getTeamRegistrations(Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));

        Map<Long, TeamRegistrationDto> byTeamId = new LinkedHashMap<>();
        for (TournamentTeamRegistration reg : registrationRepository.findByTournamentIdWithTeam(tournamentId)) {
            Team t = reg.getTeam();
            byTeamId.put(t.getId(), new TeamRegistrationDto(
                reg.getId(),
                tournamentId,
                t.getId(),
                t.getName(),
                t.getShortCode(),
                t.isActive(),
                reg.getStatus(),
                reg.getRegisteredAt(),
                reg.getReviewedAt()
            ));
        }
        // Include any legacy directly-attached teams as APPROVED
        for (Team t : tournament.getTeams()) {
            byTeamId.putIfAbsent(t.getId(), new TeamRegistrationDto(
                null,
                tournamentId,
                t.getId(),
                t.getName(),
                t.getShortCode(),
                t.isActive(),
                "APPROVED",
                null,
                null
            ));
        }
        return new ArrayList<>(byTeamId.values());
    }

    @Transactional
    public TeamRegistrationDto registerTeam(Long tournamentId, Long teamId, Authentication authentication) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        String st = tournament.getStatus() != null ? tournament.getStatus().toUpperCase() : "UPCOMING";
        if ("ARCHIVED".equals(st) || "COMPLETED".equals(st) || "CANCELLED".equals(st)) {
            throw new IllegalArgumentException("Registrations are closed for " + tournament.getStatus() + " tournaments");
        }

        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
        if (!team.isActive()) {
            throw new IllegalArgumentException("Inactive teams cannot register for a tournament");
        }
        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }
        if (registrationRepository.existsByTournamentIdAndTeamId(tournamentId, teamId)
            || tournament.getTeams().stream().anyMatch(t -> t.getId().equals(teamId))) {
            throw new DuplicateResourceException("teamId", "Team is already registered for this tournament");
        }

        long approvedCount = Math.max(
            tournament.getTeams().size(),
            registrationRepository.countByTournamentIdAndStatus(tournamentId, "APPROVED")
        );
        if (tournament.getMaxTeams() != null && approvedCount >= tournament.getMaxTeams()) {
            throw new IllegalArgumentException("Tournament has reached maximum team capacity (" + tournament.getMaxTeams() + ")");
        }

        TournamentTeamRegistration reg = new TournamentTeamRegistration();
        reg.setTournament(tournament);
        reg.setTeam(team);
        reg.setStatus("PENDING");
        reg.setRegisteredAt(Instant.now());
        TournamentTeamRegistration saved = registrationRepository.save(reg);
        return new TeamRegistrationDto(
            saved.getId(), tournamentId, team.getId(), team.getName(), team.getShortCode(),
            team.isActive(), saved.getStatus(), saved.getRegisteredAt(), saved.getReviewedAt()
        );
    }

    @Transactional
    public TeamRegistrationDto reviewTeamRegistration(Long tournamentId, Long teamId, String status) {
        return reviewTeamRegistration(tournamentId, teamId, status, null);
    }

    @Transactional
    public TeamRegistrationDto reviewTeamRegistration(
        Long tournamentId,
        Long teamId,
        String status,
        Authentication authentication
    ) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
            .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
        if (authentication != null) {
            accessControl.assertTournamentOrganizerOrAdmin(tournament, authentication);
        }
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));

        String normalized = status.trim().toUpperCase();
        if (!"APPROVED".equals(normalized) && !"REJECTED".equals(normalized)) {
            throw new IllegalArgumentException("Registration review status must be APPROVED or REJECTED");
        }

        TournamentTeamRegistration reg = registrationRepository.findByTournamentIdAndTeamId(tournamentId, teamId)
            .orElseGet(() -> {
                TournamentTeamRegistration r = new TournamentTeamRegistration();
                r.setTournament(tournament);
                r.setTeam(team);
                r.setRegisteredAt(Instant.now());
                return r;
            });

        if ("APPROVED".equals(normalized)) {
            if (!team.isActive()) {
                throw new IllegalArgumentException("Cannot approve an inactive team");
            }
            boolean alreadyApproved = tournament.getTeams().stream().anyMatch(t -> t.getId().equals(teamId));
            if (!alreadyApproved && tournament.getMaxTeams() != null && tournament.getTeams().size() >= tournament.getMaxTeams()) {
                throw new IllegalArgumentException("Tournament has reached maximum team capacity (" + tournament.getMaxTeams() + ")");
            }
            tournament.getTeams().add(team);
            tournamentRepository.save(tournament);
        } else {
            boolean hasMatches = tournament.getMatches().stream()
                .anyMatch(m -> m.getTeam1().getId().equals(teamId) || m.getTeam2().getId().equals(teamId));
            if (!hasMatches) {
                tournament.getTeams().removeIf(t -> t.getId().equals(teamId));
                tournamentRepository.save(tournament);
            }
        }

        reg.setStatus(normalized);
        reg.setReviewedAt(Instant.now());
        TournamentTeamRegistration saved = registrationRepository.save(reg);
        return new TeamRegistrationDto(
            saved.getId(), tournamentId, team.getId(), team.getName(), team.getShortCode(),
            team.isActive(), saved.getStatus(), saved.getRegisteredAt(), saved.getReviewedAt()
        );
    }

    private void applyRequest(Tournament t, TournamentRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("End date must be on or after start date");
        }

        t.setName(req.name().trim());
        t.setShortCode(req.shortCode() != null ? req.shortCode().trim().toUpperCase() : null);
        t.setLogoUrl(req.logoUrl());
        t.setSeason(req.season());
        t.setOrganizerName(req.organizerName().trim());
        t.setLocation(req.location().trim());
        t.setStartDate(req.startDate());
        t.setEndDate(req.endDate());
        t.setRegistrationDeadline(req.registrationDeadline());
        t.setFormat(req.format().trim());
        t.setTournamentType(req.tournamentType().trim());
        t.setMaxTeams(req.maxTeams() != null ? req.maxTeams() : 8);
        t.setStatus(req.status() != null && !req.status().isBlank() ? req.status().trim() : "Upcoming");
        t.setEntryFee(req.entryFee());
        t.setContactDetails(req.contactDetails());
        t.setDescription(req.description());
        t.setVenueInfo(req.venueInfo());
        t.setRulesSummary(req.rulesSummary());
        if (req.winPoints() != null) t.setWinPoints(req.winPoints());
        if (req.tiePoints() != null) t.setTiePoints(req.tiePoints());
        if (req.noResultPoints() != null) t.setNoResultPoints(req.noResultPoints());
        if (req.lossPoints() != null) t.setLossPoints(req.lossPoints());
        if (req.qualifiersCount() != null) t.setQualifiersCount(req.qualifiersCount());
        if (req.tieBreakerRule() != null && !req.tieBreakerRule().isBlank()) {
            t.setTieBreakerRule(req.tieBreakerRule().trim().toUpperCase());
        }
        if (req.excludeNoResultFromNrr() != null) {
            t.setExcludeNoResultFromNrr(req.excludeNoResultFromNrr());
        }

        if (req.participatingTeamIds() != null) {
            Set<Team> teams = new HashSet<>(teamRepository.findAllById(req.participatingTeamIds()));
            t.setTeams(teams);
        }
    }

    public TournamentSummaryDto toDto(Tournament t, boolean includeTeams) {
        List<TeamSummaryDto> teams = includeTeams
            ? t.getTeams().stream().map(team -> teamService.toDto(team, false)).toList()
            : List.of();

        return new TournamentSummaryDto(
            t.getId(),
            t.getName(),
            t.getShortCode(),
            t.getLogoUrl(),
            t.getSeason(),
            t.getOrganizer() != null ? t.getOrganizer().getId() : null,
            t.getOrganizerName(),
            t.getLocation(),
            t.getStartDate(),
            t.getEndDate(),
            t.getRegistrationDeadline(),
            t.getFormat(),
            t.getTournamentType(),
            t.getMaxTeams(),
            t.getStatus(),
            t.getDescription(),
            teams,
            t.getVenueInfo(),
            t.getRulesSummary(),
            t.getWinPoints(),
            t.getTiePoints(),
            t.getNoResultPoints(),
            t.getLossPoints(),
            t.getQualifiersCount(),
            t.getTieBreakerRule(),
            t.isExcludeNoResultFromNrr()
        );
    }
}

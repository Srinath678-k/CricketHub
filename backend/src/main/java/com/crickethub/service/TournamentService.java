package com.crickethub.service;

import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.TeamSummaryDto;
import com.crickethub.dto.TournamentRequest;
import com.crickethub.dto.TournamentSummaryDto;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;

    public TournamentService(
        TournamentRepository tournamentRepository,
        TeamRepository teamRepository,
        TeamService teamService,
        NotificationService notificationService,
        UserRepository userRepository,
        AccessControlService accessControl
    ) {
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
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
        tournamentRepository.delete(tournament);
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

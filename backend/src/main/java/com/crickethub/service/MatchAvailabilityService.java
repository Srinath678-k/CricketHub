package com.crickethub.service;

import com.crickethub.dto.MatchAvailabilityDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.MatchAvailability;
import com.crickethub.entity.Player;
import com.crickethub.entity.User;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.MatchAvailabilityRepository;
import com.crickethub.repository.MatchRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class MatchAvailabilityService {

    private static final Set<String> VALID_STATUSES = Set.of("YES", "NO", "MAYBE");

    private final MatchAvailabilityRepository availabilityRepository;
    private final MatchRepository matchRepository;
    private final AccessControlService accessControl;

    public MatchAvailabilityService(
        MatchAvailabilityRepository availabilityRepository,
        MatchRepository matchRepository,
        AccessControlService accessControl
    ) {
        this.availabilityRepository = availabilityRepository;
        this.matchRepository = matchRepository;
        this.accessControl = accessControl;
    }

    @Transactional
    public MatchAvailabilityDto updateAvailability(
        Long matchId,
        MatchAvailabilityDto.UpdateAvailabilityRequest req,
        Authentication authentication
    ) {
        User user = accessControl.requireCurrentUser(authentication);
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        String status = req.status().trim().toUpperCase(Locale.ENGLISH);
        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Availability status must be YES, NO, or MAYBE");
        }

        if (!isParticipantInMatch(user, match) && !accessControl.isAdmin(user)) {
            throw new AccessDeniedException("Only rostered players or captains of the participating teams can set match availability");
        }

        MatchAvailability avail = availabilityRepository.findByMatchIdAndUserId(matchId, user.getId())
            .orElseGet(() -> {
                MatchAvailability created = new MatchAvailability();
                created.setMatch(match);
                created.setUser(user);
                created.setPlayer(user.getPlayerProfile());
                return created;
            });

        avail.setStatus(status);
        avail.setNote(req.note() != null ? req.note().trim() : null);
        return toDto(availabilityRepository.save(avail));
    }

    @Transactional(readOnly = true)
    public List<MatchAvailabilityDto> getMatchAvailability(Long matchId, Authentication authentication) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));
        User user = accessControl.requireCurrentUser(authentication);

        boolean isCaptainOrAdmin = isCaptainOrCreatorOrAdmin(user, match);
        if (isCaptainOrAdmin) {
            return availabilityRepository.findByMatchIdOrderByUpdatedAtDesc(matchId)
                .stream()
                .map(this::toDto)
                .toList();
        }

        return availabilityRepository.findByMatchIdAndUserId(matchId, user.getId())
            .map(a -> List.of(toDto(a)))
            .orElse(List.of());
    }

    private boolean isParticipantInMatch(User user, Match match) {
        if (isCaptainOrCreatorOrAdmin(user, match)) return true;
        Player p = user.getPlayerProfile();
        if (p == null || p.getCurrentTeam() == null) return false;
        Long teamId = p.getCurrentTeam().getId();
        return teamId.equals(match.getTeam1().getId()) || teamId.equals(match.getTeam2().getId());
    }

    private boolean isCaptainOrCreatorOrAdmin(User user, Match match) {
        if (accessControl.isAdmin(user)) return true;
        if (match.getCreatedBy() != null && match.getCreatedBy().getId().equals(user.getId())) return true;
        if (match.getTeam1().getCaptain() != null && match.getTeam1().getCaptain().getId().equals(user.getId())) return true;
        return match.getTeam2().getCaptain() != null && match.getTeam2().getCaptain().getId().equals(user.getId());
    }

    private MatchAvailabilityDto toDto(MatchAvailability a) {
        return new MatchAvailabilityDto(
            a.getId(),
            a.getMatch().getId(),
            a.getUser().getId(),
            a.getUser().getFullName(),
            a.getPlayer() != null ? a.getPlayer().getId() : null,
            a.getStatus(),
            a.getNote(),
            a.getUpdatedAt()
        );
    }
}

package com.crickethub.service;

import com.crickethub.entity.Match;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AccessControlService {

    private final UserRepository userRepository;

    public AccessControlService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return userRepository.findByIdentifier(authentication.getName())
            .orElseThrow(() -> new AccessDeniedException("Authenticated user account not found"));
    }

    public User resolveOptionalUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            return null;
        }
        return userRepository.findByIdentifier(authentication.getName()).orElse(null);
    }

    public boolean isAdmin(User user) {
        return user != null && user.getAccountRole() == Role.ADMIN;
    }

    public boolean hasRole(Authentication authentication, String roleAuthority) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
            .anyMatch(a -> roleAuthority.equalsIgnoreCase(a.getAuthority()));
    }

    public void assertTeamCaptainOrAdmin(Team team, Authentication authentication) {
        if (hasRole(authentication, "ROLE_ADMIN")) return;
        User user = requireCurrentUser(authentication);
        if (isAdmin(user)) return;
        if (team.getCaptain() != null && team.getCaptain().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Only the team captain or an administrator can manage this team");
    }

    public void assertPlayerOwnerOrAdmin(com.crickethub.entity.Player player, Authentication authentication) {
        if (hasRole(authentication, "ROLE_ADMIN")) return;
        User user = requireCurrentUser(authentication);
        if (isAdmin(user)) return;
        if (player.getUser() != null && player.getUser().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Only the player profile owner or an administrator can edit this profile");
    }

    public void assertTournamentOrganizerOrAdmin(Tournament tournament, Authentication authentication) {
        if (hasRole(authentication, "ROLE_ADMIN")) return;
        User user = requireCurrentUser(authentication);
        if (isAdmin(user)) return;
        if (tournament.getOrganizer() != null && tournament.getOrganizer().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Only the tournament organizer or an administrator can manage this tournament");
    }

    public boolean canScoreMatch(Match match, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return false;
        if (hasRole(authentication, "ROLE_ADMIN") || hasRole(authentication, "ROLE_SCORER")) return true;
        User user = resolveOptionalUser(authentication);
        if (user == null) return false;
        if (isAdmin(user)) return true;
        if (match.getCreatedBy() != null && match.getCreatedBy().getId().equals(user.getId())) {
            return true;
        }
        if (match.getTeam1() != null && match.getTeam1().getCaptain() != null
            && match.getTeam1().getCaptain().getId().equals(user.getId())) {
            return true;
        }
        return match.getTeam2() != null && match.getTeam2().getCaptain() != null
            && match.getTeam2().getCaptain().getId().equals(user.getId());
    }

    public void assertMatchScoringAuthorized(Match match, Authentication authentication) {
        if (!canScoreMatch(match, authentication)) {
            throw new AccessDeniedException("Only a match captain, creator, or administrator can score or edit this match");
        }
    }
}

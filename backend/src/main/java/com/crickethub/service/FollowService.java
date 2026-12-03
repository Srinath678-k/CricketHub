package com.crickethub.service;

import com.crickethub.dto.FollowingSummaryDto;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.User;
import com.crickethub.entity.UserPlayerFollow;
import com.crickethub.entity.UserTeamFollow;
import com.crickethub.entity.UserTournamentFollow;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.UserPlayerFollowRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.repository.UserTeamFollowRepository;
import com.crickethub.repository.UserTournamentFollowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FollowService {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRepository tournamentRepository;
    private final UserTeamFollowRepository teamFollowRepository;
    private final UserPlayerFollowRepository playerFollowRepository;
    private final UserTournamentFollowRepository tournamentFollowRepository;

    public FollowService(
        UserRepository userRepository,
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        TournamentRepository tournamentRepository,
        UserTeamFollowRepository teamFollowRepository,
        UserPlayerFollowRepository playerFollowRepository,
        UserTournamentFollowRepository tournamentFollowRepository
    ) {
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.tournamentRepository = tournamentRepository;
        this.teamFollowRepository = teamFollowRepository;
        this.playerFollowRepository = playerFollowRepository;
        this.tournamentFollowRepository = tournamentFollowRepository;
    }

    @Transactional
    public FollowingSummaryDto followTeam(Long userId, Long teamId) {
        if (!teamFollowRepository.existsByUserIdAndTeamId(userId, teamId)) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));
            UserTeamFollow follow = new UserTeamFollow();
            follow.setUser(user);
            follow.setTeam(team);
            teamFollowRepository.save(follow);
        }
        return getFollowing(userId);
    }

    @Transactional
    public FollowingSummaryDto unfollowTeam(Long userId, Long teamId) {
        teamFollowRepository.findByUserIdAndTeamId(userId, teamId)
            .ifPresent(teamFollowRepository::delete);
        return getFollowing(userId);
    }

    @Transactional
    public FollowingSummaryDto followPlayer(Long userId, Long playerId) {
        if (!playerFollowRepository.existsByUserIdAndPlayerId(userId, playerId)) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + playerId));
            UserPlayerFollow follow = new UserPlayerFollow();
            follow.setUser(user);
            follow.setPlayer(player);
            playerFollowRepository.save(follow);
        }
        return getFollowing(userId);
    }

    @Transactional
    public FollowingSummaryDto unfollowPlayer(Long userId, Long playerId) {
        playerFollowRepository.findByUserIdAndPlayerId(userId, playerId)
            .ifPresent(playerFollowRepository::delete);
        return getFollowing(userId);
    }

    @Transactional
    public FollowingSummaryDto followTournament(Long userId, Long tournamentId) {
        if (!tournamentFollowRepository.existsByUserIdAndTournamentId(userId, tournamentId)) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found with id: " + tournamentId));
            UserTournamentFollow follow = new UserTournamentFollow();
            follow.setUser(user);
            follow.setTournament(tournament);
            tournamentFollowRepository.save(follow);
        }
        return getFollowing(userId);
    }

    @Transactional
    public FollowingSummaryDto unfollowTournament(Long userId, Long tournamentId) {
        tournamentFollowRepository.findByUserIdAndTournamentId(userId, tournamentId)
            .ifPresent(tournamentFollowRepository::delete);
        return getFollowing(userId);
    }

    @Transactional(readOnly = true)
    public FollowingSummaryDto getFollowing(Long userId) {
        List<FollowingSummaryDto.FollowedTeamDto> teams = teamFollowRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(f -> new FollowingSummaryDto.FollowedTeamDto(
                f.getTeam().getId(),
                f.getTeam().getName(),
                f.getTeam().getShortName(),
                f.getTeam().getCity()
            ))
            .toList();

        List<FollowingSummaryDto.FollowedPlayerDto> players = playerFollowRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(f -> new FollowingSummaryDto.FollowedPlayerDto(
                f.getPlayer().getId(),
                f.getPlayer().getFullName(),
                f.getPlayer().getPlayingRole(),
                f.getPlayer().getNationality()
            ))
            .toList();

        List<FollowingSummaryDto.FollowedTournamentDto> tournaments = tournamentFollowRepository
            .findByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(f -> new FollowingSummaryDto.FollowedTournamentDto(
                f.getTournament().getId(),
                f.getTournament().getName(),
                f.getTournament().getFormat(),
                f.getTournament().getStatus(),
                f.getTournament().getSeason()
            ))
            .toList();

        return new FollowingSummaryDto(teams, players, tournaments);
    }

    @Transactional(readOnly = true)
    public List<User> getTeamFollowers(Long teamId) {
        if (teamId == null) return List.of();
        return teamFollowRepository.findByTeamId(teamId).stream()
            .map(UserTeamFollow::getUser)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<User> getPlayerFollowers(Long playerId) {
        if (playerId == null) return List.of();
        return playerFollowRepository.findByPlayerId(playerId).stream()
            .map(UserPlayerFollow::getUser)
            .toList();
    }
}

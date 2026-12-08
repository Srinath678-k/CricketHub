package com.crickethub.service;

import com.crickethub.dto.PlayingXiDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.MatchPlayingXi;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.MatchPlayingXiRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PlayingXiService {

    private final MatchPlayingXiRepository playingXiRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final AccessControlService accessControl;

    public PlayingXiService(
        MatchPlayingXiRepository playingXiRepository,
        MatchRepository matchRepository,
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        AccessControlService accessControl
    ) {
        this.playingXiRepository = playingXiRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.accessControl = accessControl;
    }

    @Transactional
    public PlayingXiDto setPlayingXi(
        Long matchId,
        PlayingXiDto.SetPlayingXiRequest req,
        Authentication authentication
    ) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        if ("LIVE".equalsIgnoreCase(match.getStatus())
            || "COMPLETED".equalsIgnoreCase(match.getStatus())
            || "ABANDONED".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalArgumentException("Playing XI is locked once the match has started or concluded");
        }

        Team team = teamRepository.findById(req.teamId())
            .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + req.teamId()));

        if (!team.getId().equals(match.getTeam1().getId()) && !team.getId().equals(match.getTeam2().getId())) {
            throw new IllegalArgumentException("Team is not participating in this match");
        }

        if (authentication != null) {
            accessControl.assertTeamCaptainOrAdmin(team, authentication);
        }

        long starterCount = req.players().stream().filter(p -> !p.substitute()).count();
        long subCount = req.players().stream().filter(PlayingXiDto.PlayingXiPlayerInput::substitute).count();
        if (starterCount != 11) {
            throw new IllegalArgumentException("Playing XI must contain exactly 11 starting players");
        }
        if (subCount > 4) {
            throw new IllegalArgumentException("At most 4 substitute players can be nominated");
        }

        long captainCount = req.players().stream().filter(PlayingXiDto.PlayingXiPlayerInput::captain).count();
        long keeperCount = req.players().stream().filter(PlayingXiDto.PlayingXiPlayerInput::wicketkeeper).count();
        if (captainCount > 1) {
            throw new IllegalArgumentException("Only one captain can be assigned in the Playing XI");
        }
        if (keeperCount > 1) {
            throw new IllegalArgumentException("Only one wicketkeeper can be assigned in the Playing XI");
        }

        Set<Long> seenPlayers = new HashSet<>();
        Set<Integer> seenOrders = new HashSet<>();
        List<MatchPlayingXi> toSave = new ArrayList<>();

        for (PlayingXiDto.PlayingXiPlayerInput input : req.players()) {
            if (!seenPlayers.add(input.playerId())) {
                throw new IllegalArgumentException("Duplicate player in Playing XI");
            }
            if (!seenOrders.add(input.battingOrder())) {
                throw new IllegalArgumentException("Duplicate batting order position: " + input.battingOrder());
            }
            if (input.substitute() && (input.captain() || input.wicketkeeper())) {
                throw new IllegalArgumentException("Substitute players cannot be designated as captain or wicketkeeper");
            }
            Player player = playerRepository.findById(input.playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Player not found with id: " + input.playerId()));

            boolean inSquad = (player.getCurrentTeam() != null && player.getCurrentTeam().getId().equals(team.getId()))
                || team.getPlayers().stream().anyMatch(p -> p.getId().equals(player.getId()));
            if (!inSquad) {
                throw new IllegalArgumentException(player.getFullName() + " is not in the " + team.getName() + " roster");
            }

            MatchPlayingXi entry = new MatchPlayingXi();
            entry.setMatch(match);
            entry.setTeam(team);
            entry.setPlayer(player);
            entry.setBattingOrder(input.battingOrder());
            entry.setCaptain(input.captain());
            entry.setWicketkeeper(input.wicketkeeper());
            entry.setSubstitute(input.substitute());
            toSave.add(entry);
        }

        playingXiRepository.deleteByMatchIdAndTeamId(matchId, team.getId());
        playingXiRepository.flush();
        List<MatchPlayingXi> saved = playingXiRepository.saveAll(toSave);

        return toDto(matchId, team, saved);
    }

    @Transactional(readOnly = true)
    public List<PlayingXiDto> getPlayingXi(Long matchId) {
        Match match = matchRepository.findById(matchId)
            .orElseThrow(() -> new ResourceNotFoundException("Match not found with id: " + matchId));

        List<MatchPlayingXi> t1 = playingXiRepository.findByMatchIdAndTeamIdOrderByBattingOrderAsc(matchId, match.getTeam1().getId());
        List<MatchPlayingXi> t2 = playingXiRepository.findByMatchIdAndTeamIdOrderByBattingOrderAsc(matchId, match.getTeam2().getId());

        return List.of(
            toDto(matchId, match.getTeam1(), t1),
            toDto(matchId, match.getTeam2(), t2)
        );
    }

    private PlayingXiDto toDto(Long matchId, Team team, List<MatchPlayingXi> entries) {
        List<PlayingXiDto.PlayingXiEntryDto> list = entries.stream()
            .map(e -> new PlayingXiDto.PlayingXiEntryDto(
                e.getPlayer().getId(),
                e.getPlayer().getFullName(),
                e.getPlayer().getPlayingRole(),
                e.getBattingOrder(),
                e.isCaptain(),
                e.isWicketkeeper(),
                e.isSubstitute()
            ))
            .toList();
        return new PlayingXiDto(matchId, team.getId(), team.getName(), list);
    }
}

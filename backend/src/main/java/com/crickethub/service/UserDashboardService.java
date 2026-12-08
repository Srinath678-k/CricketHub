package com.crickethub.service;

import com.crickethub.dto.FollowingSummaryDto;
import com.crickethub.dto.MatchSummaryDto;
import com.crickethub.dto.NotificationSummaryDto;
import com.crickethub.dto.PersonalizedFeedDto;
import com.crickethub.dto.UserDashboardDto;
import com.crickethub.dto.UserProfileDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.NotificationType;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserDashboardService {

    private final UserProfileService profileService;
    private final FollowService followService;
    private final MatchRepository matchRepository;
    private final PlayerInningsStatsRepository statsRepository;
    private final NotificationService notificationService;

    public UserDashboardService(
        UserProfileService profileService,
        FollowService followService,
        MatchRepository matchRepository,
        PlayerInningsStatsRepository statsRepository,
        NotificationService notificationService
    ) {
        this.profileService = profileService;
        this.followService = followService;
        this.matchRepository = matchRepository;
        this.statsRepository = statsRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public UserDashboardDto getDashboard(Long userId) {
        UserProfileDto profile = profileService.getProfile(userId);
        FollowingSummaryDto following = followService.getFollowing(userId);
        Set<Long> favTeamIds = following.teams().stream()
            .map(FollowingSummaryDto.FollowedTeamDto::id)
            .collect(Collectors.toSet());

        List<MatchSummaryDto> liveMatches = matchRepository
            .findByStatusIgnoreCaseOrderByMatchDateDesc("LIVE", PageRequest.of(0, 6))
            .stream()
            .map(this::toMatchDto)
            .toList();

        List<Match> upcomingSource = favTeamIds.isEmpty()
            ? matchRepository.findByStatusIgnoreCaseOrderByMatchDateAsc("UPCOMING", PageRequest.of(0, 6))
            : matchRepository.findByStatusAndTeamIdsAsc("UPCOMING", favTeamIds, PageRequest.of(0, 6));
        List<MatchSummaryDto> upcomingFavMatches = upcomingSource.stream()
            .map(this::toMatchDto)
            .toList();

        List<Match> completedSource = favTeamIds.isEmpty()
            ? matchRepository.findByStatusIgnoreCaseOrderByMatchDateDesc("COMPLETED", PageRequest.of(0, 6))
            : matchRepository.findByStatusAndTeamIdsDesc("COMPLETED", favTeamIds, PageRequest.of(0, 6));
        List<MatchSummaryDto> recentResults = completedSource.stream()
            .map(this::toMatchDto)
            .toList();

        List<UserDashboardDto.PlayerPerformanceSummaryDto> playerPerformances = loadPlayerPerformances(following.players());
        List<NotificationSummaryDto> latestNotifications = notificationService.getUserNotifications(userId, null)
            .stream()
            .limit(5)
            .toList();

        return new UserDashboardDto(
            profile,
            following.teams(),
            following.players(),
            following.tournaments(),
            upcomingFavMatches,
            recentResults,
            liveMatches,
            playerPerformances,
            latestNotifications
        );
    }

    @Transactional(readOnly = true)
    public PersonalizedFeedDto getFeed(Long userId, String filter) {
        String normalizedFilter = filter != null && !filter.isBlank()
            ? filter.trim().toUpperCase(Locale.ENGLISH)
            : "ALL";

        FollowingSummaryDto following = followService.getFollowing(userId);
        Set<Long> favTeamIds = following.teams().stream()
            .map(FollowingSummaryDto.FollowedTeamDto::id)
            .collect(Collectors.toSet());

        List<MatchSummaryDto> upcoming = List.of();
        List<MatchSummaryDto> live = List.of();
        List<MatchSummaryDto> completed = List.of();
        List<UserDashboardDto.PlayerPerformanceSummaryDto> performances = List.of();
        List<NotificationSummaryDto> tournamentUpdates = List.of();

        if ("ALL".equals(normalizedFilter) || "UPCOMING".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            List<Match> src = favTeamIds.isEmpty()
                ? matchRepository.findByStatusIgnoreCaseOrderByMatchDateAsc("UPCOMING", PageRequest.of(0, 10))
                : matchRepository.findByStatusAndTeamIdsAsc("UPCOMING", favTeamIds, PageRequest.of(0, 10));
            upcoming = src.stream().map(this::toMatchDto).toList();
        }
        if ("ALL".equals(normalizedFilter) || "LIVE".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            List<Match> src = favTeamIds.isEmpty()
                ? matchRepository.findByStatusIgnoreCaseOrderByMatchDateDesc("LIVE", PageRequest.of(0, 10))
                : matchRepository.findByStatusAndTeamIdsDesc("LIVE", favTeamIds, PageRequest.of(0, 10));
            live = src.stream().map(this::toMatchDto).toList();
        }
        if ("ALL".equals(normalizedFilter) || "COMPLETED".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            List<Match> src = favTeamIds.isEmpty()
                ? matchRepository.findByStatusIgnoreCaseOrderByMatchDateDesc("COMPLETED", PageRequest.of(0, 10))
                : matchRepository.findByStatusAndTeamIdsDesc("COMPLETED", favTeamIds, PageRequest.of(0, 10));
            completed = src.stream().map(this::toMatchDto).toList();
        }
        if ("ALL".equals(normalizedFilter) || "PLAYERS".equals(normalizedFilter)) {
            performances = loadPlayerPerformances(following.players());
        }
        if ("ALL".equals(normalizedFilter)) {
            tournamentUpdates = notificationService.getUserNotifications(userId, NotificationType.TOURNAMENT_UPDATE.name())
                .stream()
                .limit(8)
                .toList();
        }

        return new PersonalizedFeedDto(
            normalizedFilter,
            upcoming,
            live,
            completed,
            performances,
            tournamentUpdates
        );
    }

    private List<UserDashboardDto.PlayerPerformanceSummaryDto> loadPlayerPerformances(
        List<FollowingSummaryDto.FollowedPlayerDto> players
    ) {
        List<UserDashboardDto.PlayerPerformanceSummaryDto> result = new ArrayList<>();
        for (FollowingSummaryDto.FollowedPlayerDto player : players) {
            List<PlayerInningsStats> stats = statsRepository.findFilteredByPlayer(player.id(), null, null, null);
            stats.stream().limit(3).forEach(st -> {
                Match m = st.getInnings().getMatch();
                String title = m.getMatchTitle() != null
                    ? m.getMatchTitle()
                    : m.getTeam1().getShortName() + " vs " + m.getTeam2().getShortName();
                result.add(new UserDashboardDto.PlayerPerformanceSummaryDto(
                    player.id(),
                    player.fullName(),
                    m.getId(),
                    title,
                    st.getRuns(),
                    st.getBallsFaced(),
                    st.getWicketsTaken(),
                    st.getRunsConceded()
                ));
            });
        }
        return result;
    }

    private boolean involvesAnyTeam(Match match, Set<Long> teamIds) {
        return teamIds.contains(match.getTeam1().getId()) || teamIds.contains(match.getTeam2().getId());
    }

    private MatchSummaryDto toMatchDto(Match m) {
        return new MatchSummaryDto(
            m.getId(),
            m.getMatchTitle(),
            m.getTeam1().getId(),
            m.getTeam1().getName(),
            m.getTeam1().getShortName(),
            m.getTeam1().getCaptain() != null ? m.getTeam1().getCaptain().getId() : null,
            m.getTeam2().getId(),
            m.getTeam2().getName(),
            m.getTeam2().getShortName(),
            m.getTeam2().getCaptain() != null ? m.getTeam2().getCaptain().getId() : null,
            m.getCreatedBy() != null ? m.getCreatedBy().getId() : null,
            m.getTournament() != null ? m.getTournament().getId() : null,
            m.getTournament() != null ? m.getTournament().getName() : null,
            m.getFormat(),
            m.getOvers(),
            m.getMatchDate(),
            m.getMatchTime(),
            m.getVenue(),
            m.getStatus(),
            m.getTossWinner(),
            m.getTossDecision(),
            m.getResultSummary(),
            m.getWinningTeamName(),
            m.getDescription()
        );
    }
}

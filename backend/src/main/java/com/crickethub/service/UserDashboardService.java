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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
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

        List<Match> allMatches = matchRepository.findAll();
        List<MatchSummaryDto> liveMatches = allMatches.stream()
            .filter(m -> "LIVE".equalsIgnoreCase(m.getStatus()))
            .map(this::toMatchDto)
            .limit(6)
            .toList();

        List<MatchSummaryDto> upcomingFavMatches = allMatches.stream()
            .filter(m -> "UPCOMING".equalsIgnoreCase(m.getStatus()))
            .filter(m -> favTeamIds.isEmpty() || involvesAnyTeam(m, favTeamIds))
            .sorted(Comparator.comparing(Match::getMatchDate))
            .map(this::toMatchDto)
            .limit(6)
            .toList();

        List<MatchSummaryDto> recentResults = allMatches.stream()
            .filter(m -> "COMPLETED".equalsIgnoreCase(m.getStatus()))
            .filter(m -> favTeamIds.isEmpty() || involvesAnyTeam(m, favTeamIds))
            .sorted(Comparator.comparing(Match::getMatchDate).reversed())
            .map(this::toMatchDto)
            .limit(6)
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

        List<Match> allMatches = matchRepository.findAll();
        List<Match> teamMatches = favTeamIds.isEmpty()
            ? allMatches
            : allMatches.stream().filter(m -> involvesAnyTeam(m, favTeamIds)).toList();

        List<MatchSummaryDto> upcoming = List.of();
        List<MatchSummaryDto> live = List.of();
        List<MatchSummaryDto> completed = List.of();
        List<UserDashboardDto.PlayerPerformanceSummaryDto> performances = List.of();
        List<NotificationSummaryDto> tournamentUpdates = List.of();

        if ("ALL".equals(normalizedFilter) || "UPCOMING".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            upcoming = teamMatches.stream()
                .filter(m -> "UPCOMING".equalsIgnoreCase(m.getStatus()))
                .sorted(Comparator.comparing(Match::getMatchDate))
                .map(this::toMatchDto)
                .limit(10)
                .toList();
        }
        if ("ALL".equals(normalizedFilter) || "LIVE".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            live = teamMatches.stream()
                .filter(m -> "LIVE".equalsIgnoreCase(m.getStatus()))
                .map(this::toMatchDto)
                .limit(10)
                .toList();
        }
        if ("ALL".equals(normalizedFilter) || "COMPLETED".equals(normalizedFilter) || "TEAMS".equals(normalizedFilter)) {
            completed = teamMatches.stream()
                .filter(m -> "COMPLETED".equalsIgnoreCase(m.getStatus()))
                .sorted(Comparator.comparing(Match::getMatchDate).reversed())
                .map(this::toMatchDto)
                .limit(10)
                .toList();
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

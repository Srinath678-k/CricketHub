package com.crickethub.dto;

import java.util.List;

public record UserDashboardDto(
    UserProfileDto profile,
    List<FollowingSummaryDto.FollowedTeamDto> favoriteTeams,
    List<FollowingSummaryDto.FollowedPlayerDto> favoritePlayers,
    List<FollowingSummaryDto.FollowedTournamentDto> followedTournaments,
    List<MatchSummaryDto> upcomingFavoriteMatches,
    List<MatchSummaryDto> recentResults,
    List<MatchSummaryDto> liveMatches,
    List<PlayerPerformanceSummaryDto> favoritePlayerPerformances,
    List<NotificationSummaryDto> latestNotifications
) {
    public record PlayerPerformanceSummaryDto(
        Long playerId,
        String playerName,
        Long matchId,
        String matchTitle,
        int runsScored,
        int ballsFaced,
        int wicketsTaken,
        int runsConceded
    ) {}
}

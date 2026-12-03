package com.crickethub.dto;

import java.util.List;

public record PersonalizedFeedDto(
    String filter,
    List<MatchSummaryDto> upcomingMatches,
    List<MatchSummaryDto> liveMatches,
    List<MatchSummaryDto> completedMatches,
    List<UserDashboardDto.PlayerPerformanceSummaryDto> playerPerformances,
    List<NotificationSummaryDto> tournamentUpdates
) {
}

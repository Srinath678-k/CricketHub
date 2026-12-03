package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record NotificationPreferenceDto(
    boolean matchReminders,
    boolean liveScoreUpdates,
    boolean wicketAlerts,
    boolean boundaryAlerts,
    boolean playerMilestones,
    boolean favoriteTeamAlerts,
    boolean favoritePlayerAlerts,
    boolean tournamentUpdates,
    @Min(5) @Max(1440) int reminderMinutesBefore
) {
}

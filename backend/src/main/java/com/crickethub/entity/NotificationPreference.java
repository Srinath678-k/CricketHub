package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "match_reminders", nullable = false)
    private boolean matchReminders = true;

    @Column(name = "live_score_updates", nullable = false)
    private boolean liveScoreUpdates = true;

    @Column(name = "wicket_alerts", nullable = false)
    private boolean wicketAlerts = true;

    @Column(name = "boundary_alerts", nullable = false)
    private boolean boundaryAlerts = true;

    @Column(name = "player_milestones", nullable = false)
    private boolean playerMilestones = true;

    @Column(name = "favorite_team_alerts", nullable = false)
    private boolean favoriteTeamAlerts = true;

    @Column(name = "favorite_player_alerts", nullable = false)
    private boolean favoritePlayerAlerts = true;

    @Column(name = "tournament_updates", nullable = false)
    private boolean tournamentUpdates = true;

    @Min(5)
    @Max(1440)
    @Column(name = "reminder_minutes_before", nullable = false)
    private int reminderMinutesBefore = 30;

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public boolean isMatchReminders() {
        return matchReminders;
    }

    public void setMatchReminders(boolean matchReminders) {
        this.matchReminders = matchReminders;
    }

    public boolean isLiveScoreUpdates() {
        return liveScoreUpdates;
    }

    public void setLiveScoreUpdates(boolean liveScoreUpdates) {
        this.liveScoreUpdates = liveScoreUpdates;
    }

    public boolean isWicketAlerts() {
        return wicketAlerts;
    }

    public void setWicketAlerts(boolean wicketAlerts) {
        this.wicketAlerts = wicketAlerts;
    }

    public boolean isBoundaryAlerts() {
        return boundaryAlerts;
    }

    public void setBoundaryAlerts(boolean boundaryAlerts) {
        this.boundaryAlerts = boundaryAlerts;
    }

    public boolean isPlayerMilestones() {
        return playerMilestones;
    }

    public void setPlayerMilestones(boolean playerMilestones) {
        this.playerMilestones = playerMilestones;
    }

    public boolean isFavoriteTeamAlerts() {
        return favoriteTeamAlerts;
    }

    public void setFavoriteTeamAlerts(boolean favoriteTeamAlerts) {
        this.favoriteTeamAlerts = favoriteTeamAlerts;
    }

    public boolean isFavoritePlayerAlerts() {
        return favoritePlayerAlerts;
    }

    public void setFavoritePlayerAlerts(boolean favoritePlayerAlerts) {
        this.favoritePlayerAlerts = favoritePlayerAlerts;
    }

    public boolean isTournamentUpdates() {
        return tournamentUpdates;
    }

    public void setTournamentUpdates(boolean tournamentUpdates) {
        this.tournamentUpdates = tournamentUpdates;
    }

    public int getReminderMinutesBefore() {
        return reminderMinutesBefore;
    }

    public void setReminderMinutesBefore(int reminderMinutesBefore) {
        this.reminderMinutesBefore = reminderMinutesBefore;
    }
}

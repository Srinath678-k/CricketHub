package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Entity
@Table(
    name = "matches",
    indexes = {
        @Index(name = "idx_match_status", columnList = "status"),
        @Index(name = "idx_match_date", columnList = "match_date"),
        @Index(name = "idx_match_format", columnList = "match_format")
    }
)
public class Match extends BaseEntity {

    @Column(name = "match_title", length = 180)
    private String matchTitle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "team1_id", nullable = false)
    private Team team1;

    @ManyToOne(optional = false)
    @JoinColumn(name = "team2_id", nullable = false)
    private Team team2;

    @ManyToOne
    @JoinColumn(name = "tournament_id")
    private Tournament tournament;

    @NotBlank(message = "Match format is required")
    @Column(name = "match_format", nullable = false, length = 20)
    private String format;

    @Min(1)
    @Max(50)
    @Column(name = "overs", nullable = false)
    private Integer overs = 20;

    @NotNull(message = "Match date is required")
    @Column(name = "match_date", nullable = false)
    private LocalDate matchDate;

    @NotBlank(message = "Match time is required")
    @Column(name = "match_time", nullable = false, length = 25)
    private String matchTime;

    @NotBlank(message = "Venue is required")
    @Column(name = "venue", nullable = false, length = 180)
    private String venue;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "UPCOMING";

    @Column(name = "toss_winner", length = 120)
    private String tossWinner;

    @Column(name = "toss_decision", length = 30)
    private String tossDecision;

    @Column(name = "toss_details", length = 200)
    private String tossDetails;

    @Column(name = "result_summary", length = 255)
    private String resultSummary;

    @Column(name = "winning_team_name", length = 120)
    private String winningTeamName;

    @Column(name = "player_of_the_match", length = 120)
    private String playerOfTheMatch;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "stage", length = 30)
    private String stage = "LEAGUE";

    @Column(name = "fixture_number")
    private Integer fixtureNumber;

    @Column(name = "cancellation_reason", length = 255)
    private String cancellationReason;

    @ManyToOne
    @JoinColumn(name = "created_by_user_id")
    private User createdBy;

    public String getMatchTitle() {
        return matchTitle;
    }

    public void setMatchTitle(String matchTitle) {
        this.matchTitle = matchTitle;
    }

    public Team getTeam1() {
        return team1;
    }

    public void setTeam1(Team team1) {
        this.team1 = team1;
    }

    public Team getTeam2() {
        return team2;
    }

    public void setTeam2(Team team2) {
        this.team2 = team2;
    }

    public Tournament getTournament() {
        return tournament;
    }

    public void setTournament(Tournament tournament) {
        this.tournament = tournament;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Integer getOvers() {
        return overs;
    }

    public void setOvers(Integer overs) {
        this.overs = overs;
    }

    public LocalDate getMatchDate() {
        return matchDate;
    }

    public void setMatchDate(LocalDate matchDate) {
        this.matchDate = matchDate;
    }

    public String getMatchTime() {
        return matchTime;
    }

    public void setMatchTime(String matchTime) {
        this.matchTime = matchTime;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTossWinner() {
        return tossWinner;
    }

    public void setTossWinner(String tossWinner) {
        this.tossWinner = tossWinner;
    }

    public String getTossDecision() {
        return tossDecision;
    }

    public void setTossDecision(String tossDecision) {
        this.tossDecision = tossDecision;
    }

    public String getTossDetails() {
        return tossDetails;
    }

    public void setTossDetails(String tossDetails) {
        this.tossDetails = tossDetails;
    }

    public String getResultSummary() {
        return resultSummary;
    }

    public void setResultSummary(String resultSummary) {
        this.resultSummary = resultSummary;
    }

    public String getWinningTeamName() {
        return winningTeamName;
    }

    public void setWinningTeamName(String winningTeamName) {
        this.winningTeamName = winningTeamName;
    }

    public String getPlayerOfTheMatch() {
        return playerOfTheMatch;
    }

    public void setPlayerOfTheMatch(String playerOfTheMatch) {
        this.playerOfTheMatch = playerOfTheMatch;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public Integer getFixtureNumber() {
        return fixtureNumber;
    }

    public void setFixtureNumber(Integer fixtureNumber) {
        this.fixtureNumber = fixtureNumber;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }
}

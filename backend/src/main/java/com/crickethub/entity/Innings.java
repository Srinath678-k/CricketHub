package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "innings",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_match_innings_number", columnNames = {"match_id", "innings_number"})
    }
)
public class Innings extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(optional = false)
    @JoinColumn(name = "batting_team_id", nullable = false)
    private Team battingTeam;

    @ManyToOne(optional = false)
    @JoinColumn(name = "bowling_team_id", nullable = false)
    private Team bowlingTeam;

    @Column(name = "innings_number", nullable = false)
    private Integer inningsNumber = 1;

    @Column(name = "total_runs", nullable = false)
    private Integer totalRuns = 0;

    @Column(name = "total_wickets", nullable = false)
    private Integer totalWickets = 0;

    @Column(name = "total_legal_balls", nullable = false)
    private Integer totalLegalBalls = 0;

    @Column(name = "overs_limit", nullable = false)
    private Integer oversLimit = 20;

    @Column(name = "target_runs")
    private Integer targetRuns;

    @Column(name = "wides", nullable = false)
    private Integer wides = 0;

    @Column(name = "no_balls", nullable = false)
    private Integer noBalls = 0;

    @Column(name = "byes", nullable = false)
    private Integer byes = 0;

    @Column(name = "leg_byes", nullable = false)
    private Integer legByes = 0;

    @Column(name = "total_extras", nullable = false)
    private Integer totalExtras = 0;

    @Column(name = "current_over_runs", nullable = false)
    private Integer currentOverRuns = 0;

    @ManyToOne
    @JoinColumn(name = "striker_id")
    private Player striker;

    @ManyToOne
    @JoinColumn(name = "non_striker_id")
    private Player nonStriker;

    @ManyToOne
    @JoinColumn(name = "current_bowler_id")
    private Player currentBowler;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "IN_PROGRESS";

    public String getOversCompletedFormatted() {
        int balls = totalLegalBalls != null ? totalLegalBalls : 0;
        return (balls / 6) + "." + (balls % 6);
    }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public Team getBattingTeam() { return battingTeam; }
    public void setBattingTeam(Team battingTeam) { this.battingTeam = battingTeam; }

    public Team getBowlingTeam() { return bowlingTeam; }
    public void setBowlingTeam(Team bowlingTeam) { this.bowlingTeam = bowlingTeam; }

    public Integer getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(Integer inningsNumber) { this.inningsNumber = inningsNumber; }

    public Integer getTotalRuns() { return totalRuns; }
    public void setTotalRuns(Integer totalRuns) { this.totalRuns = totalRuns; }

    public Integer getTotalWickets() { return totalWickets; }
    public void setTotalWickets(Integer totalWickets) { this.totalWickets = totalWickets; }

    public Integer getTotalLegalBalls() { return totalLegalBalls; }
    public void setTotalLegalBalls(Integer totalLegalBalls) { this.totalLegalBalls = totalLegalBalls; }

    public Integer getOversLimit() { return oversLimit; }
    public void setOversLimit(Integer oversLimit) { this.oversLimit = oversLimit; }

    public Integer getTargetRuns() { return targetRuns; }
    public void setTargetRuns(Integer targetRuns) { this.targetRuns = targetRuns; }

    public Integer getWides() { return wides; }
    public void setWides(Integer wides) { this.wides = wides; }

    public Integer getNoBalls() { return noBalls; }
    public void setNoBalls(Integer noBalls) { this.noBalls = noBalls; }

    public Integer getByes() { return byes; }
    public void setByes(Integer byes) { this.byes = byes; }

    public Integer getLegByes() { return legByes; }
    public void setLegByes(Integer legByes) { this.legByes = legByes; }

    public Integer getTotalExtras() { return totalExtras; }
    public void setTotalExtras(Integer totalExtras) { this.totalExtras = totalExtras; }

    public Integer getCurrentOverRuns() { return currentOverRuns; }
    public void setCurrentOverRuns(Integer currentOverRuns) { this.currentOverRuns = currentOverRuns; }

    public Player getStriker() { return striker; }
    public void setStriker(Player striker) { this.striker = striker; }

    public Player getNonStriker() { return nonStriker; }
    public void setNonStriker(Player nonStriker) { this.nonStriker = nonStriker; }

    public Player getCurrentBowler() { return currentBowler; }
    public void setCurrentBowler(Player currentBowler) { this.currentBowler = currentBowler; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "player_innings_stats",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_innings_player", columnNames = {"innings_id", "player_id"})
    }
)
public class PlayerInningsStats extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @ManyToOne(optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "batting_order")
    private Integer battingOrder;

    @Column(name = "runs", nullable = false)
    private Integer runs = 0;

    @Column(name = "balls_faced", nullable = false)
    private Integer ballsFaced = 0;

    @Column(name = "fours", nullable = false)
    private Integer fours = 0;

    @Column(name = "sixes", nullable = false)
    private Integer sixes = 0;

    @Column(name = "is_out", nullable = false)
    private boolean out = false;

    @Column(name = "dismissal_text", length = 150)
    private String dismissalText;

    @Column(name = "balls_bowled", nullable = false)
    private Integer ballsBowled = 0;

    @Column(name = "maidens", nullable = false)
    private Integer maidens = 0;

    @Column(name = "runs_conceded", nullable = false)
    private Integer runsConceded = 0;

    @Column(name = "wickets_taken", nullable = false)
    private Integer wicketsTaken = 0;

    public double getStrikeRate() {
        if (ballsFaced == null || ballsFaced <= 0) return 0.0;
        return Math.round(((runs * 100.0) / ballsFaced) * 10.0) / 10.0;
    }

    public double getEconomy() {
        if (ballsBowled == null || ballsBowled <= 0) return 0.0;
        return Math.round(((runsConceded * 6.0) / ballsBowled) * 100.0) / 100.0;
    }

    public String getOversBowledFormatted() {
        int b = ballsBowled != null ? ballsBowled : 0;
        return (b / 6) + "." + (b % 6);
    }

    public Innings getInnings() { return innings; }
    public void setInnings(Innings innings) { this.innings = innings; }

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public Integer getBattingOrder() { return battingOrder; }
    public void setBattingOrder(Integer battingOrder) { this.battingOrder = battingOrder; }

    public Integer getRuns() { return runs; }
    public void setRuns(Integer runs) { this.runs = runs; }

    public Integer getBallsFaced() { return ballsFaced; }
    public void setBallsFaced(Integer ballsFaced) { this.ballsFaced = ballsFaced; }

    public Integer getFours() { return fours; }
    public void setFours(Integer fours) { this.fours = fours; }

    public Integer getSixes() { return sixes; }
    public void setSixes(Integer sixes) { this.sixes = sixes; }

    public boolean isOut() { return out; }
    public void setOut(boolean out) { this.out = out; }

    public String getDismissalText() { return dismissalText; }
    public void setDismissalText(String dismissalText) { this.dismissalText = dismissalText; }

    public Integer getBallsBowled() { return ballsBowled; }
    public void setBallsBowled(Integer ballsBowled) { this.ballsBowled = ballsBowled; }

    public Integer getMaidens() { return maidens; }
    public void setMaidens(Integer maidens) { this.maidens = maidens; }

    public Integer getRunsConceded() { return runsConceded; }
    public void setRunsConceded(Integer runsConceded) { this.runsConceded = runsConceded; }

    public Integer getWicketsTaken() { return wicketsTaken; }
    public void setWicketsTaken(Integer wicketsTaken) { this.wicketsTaken = wicketsTaken; }
}

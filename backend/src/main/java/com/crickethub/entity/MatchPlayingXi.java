package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "match_playing_xi",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_match_team_player_xi", columnNames = {"match_id", "team_id", "player_id"})
    }
)
public class MatchPlayingXi extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "batting_order", nullable = false)
    private int battingOrder;

    @Column(name = "is_captain", nullable = false)
    private boolean captain;

    @Column(name = "is_wicketkeeper", nullable = false)
    private boolean wicketkeeper;

    @Column(name = "is_substitute", nullable = false)
    private boolean substitute = false;

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public int getBattingOrder() {
        return battingOrder;
    }

    public void setBattingOrder(int battingOrder) {
        this.battingOrder = battingOrder;
    }

    public boolean isCaptain() {
        return captain;
    }

    public void setCaptain(boolean captain) {
        this.captain = captain;
    }

    public boolean isWicketkeeper() {
        return wicketkeeper;
    }

    public void setWicketkeeper(boolean wicketkeeper) {
        this.wicketkeeper = wicketkeeper;
    }

    public boolean isSubstitute() {
        return substitute;
    }

    public void setSubstitute(boolean substitute) {
        this.substitute = substitute;
    }
}

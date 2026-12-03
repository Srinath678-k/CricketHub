package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "player_ranking_snapshots")
public class PlayerRankingSnapshot extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "category", nullable = false, length = 30)
    private String category; // BATTING, BOWLING, ALL_ROUNDER

    @Column(name = "match_format", nullable = false, length = 20)
    private String format = "OVERALL";

    @Column(name = "rank_position", nullable = false)
    private Integer rankPosition;

    @Column(name = "rating_points", nullable = false)
    private Double ratingPoints;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public Integer getRankPosition() { return rankPosition; }
    public void setRankPosition(Integer rankPosition) { this.rankPosition = rankPosition; }

    public Double getRatingPoints() { return ratingPoints; }
    public void setRatingPoints(Double ratingPoints) { this.ratingPoints = ratingPoints; }

    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}

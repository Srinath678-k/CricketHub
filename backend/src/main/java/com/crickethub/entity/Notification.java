package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(
    name = "notifications",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_notifications_user_event", columnNames = {"user_id", "event_key"})
    },
    indexes = {
        @jakarta.persistence.Index(name = "idx_notif_user_created", columnList = "user_id, created_at"),
        @jakarta.persistence.Index(name = "idx_notif_user_read", columnList = "user_id, is_read")
    }
)
public class Notification extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotBlank(message = "Notification category is required")
    @Column(name = "category", nullable = false, length = 60)
    private String category;

    @NotBlank(message = "Notification title is required")
    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @NotBlank(message = "Notification description is required")
    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "target_link", length = 200)
    private String targetLink;

    @Column(name = "related_match_id")
    private Long relatedMatchId;

    @Column(name = "related_team_id")
    private Long relatedTeamId;

    @Column(name = "related_player_id")
    private Long relatedPlayerId;

    @Column(name = "event_key", length = 160)
    private String eventKey;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTargetLink() {
        return targetLink;
    }

    public void setTargetLink(String targetLink) {
        this.targetLink = targetLink;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Long getRelatedMatchId() {
        return relatedMatchId;
    }

    public void setRelatedMatchId(Long relatedMatchId) {
        this.relatedMatchId = relatedMatchId;
    }

    public Long getRelatedTeamId() {
        return relatedTeamId;
    }

    public void setRelatedTeamId(Long relatedTeamId) {
        this.relatedTeamId = relatedTeamId;
    }

    public Long getRelatedPlayerId() {
        return relatedPlayerId;
    }

    public void setRelatedPlayerId(Long relatedPlayerId) {
        this.relatedPlayerId = relatedPlayerId;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }
}

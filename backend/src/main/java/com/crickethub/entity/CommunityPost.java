package com.crickethub.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(
    name = "community_posts",
    indexes = {
        @Index(name = "idx_post_created", columnList = "created_at"),
        @Index(name = "idx_post_category_created", columnList = "category, created_at"),
        @Index(name = "idx_post_author_created", columnList = "author_id, created_at")
    }
)
public class CommunityPost extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(name = "category", nullable = false, length = 32)
    private String category = "GENERAL";

    @Column(name = "title", length = 160)
    private String title;

    @Column(name = "content", nullable = false, length = 1500)
    private String content;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "related_match_id")
    private Long relatedMatchId;

    @Column(name = "related_team_id")
    private Long relatedTeamId;

    @Column(name = "related_player_id")
    private Long relatedPlayerId;

    @ManyToMany
    @JoinTable(
        name = "community_post_likes",
        joinColumns = @JoinColumn(name = "post_id"),
        inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> likedBy = new HashSet<>();

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<CommunityPostComment> comments = new ArrayList<>();

    public User getAuthor() {
        return author;
    }

    public void setAuthor(User author) {
        this.author = author;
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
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

    public Set<User> getLikedBy() {
        return likedBy;
    }

    public List<CommunityPostComment> getComments() {
        return comments;
    }
}

package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_preferences")
public class UserPreference extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "preferred_format", nullable = false, length = 20)
    private String preferredFormat = "T20";

    @Column(name = "favorite_tournament_id")
    private Long favoriteTournamentId;

    @Column(name = "preferred_country", length = 80)
    private String preferredCountry;

    @Column(name = "dashboard_layout", nullable = false, length = 20)
    private String dashboardLayout = "STANDARD";

    @Column(name = "theme", nullable = false, length = 20)
    private String theme = "DARK";

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getPreferredFormat() {
        return preferredFormat;
    }

    public void setPreferredFormat(String preferredFormat) {
        this.preferredFormat = preferredFormat;
    }

    public Long getFavoriteTournamentId() {
        return favoriteTournamentId;
    }

    public void setFavoriteTournamentId(Long favoriteTournamentId) {
        this.favoriteTournamentId = favoriteTournamentId;
    }

    public String getPreferredCountry() {
        return preferredCountry;
    }

    public void setPreferredCountry(String preferredCountry) {
        this.preferredCountry = preferredCountry;
    }

    public String getDashboardLayout() {
        return dashboardLayout;
    }

    public void setDashboardLayout(String dashboardLayout) {
        this.dashboardLayout = dashboardLayout;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }
}

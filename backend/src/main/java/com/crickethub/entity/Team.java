package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
    name = "teams",
    indexes = {
        @Index(name = "idx_team_name", columnList = "name"),
        @Index(name = "idx_team_country", columnList = "country")
    }
)
public class Team extends BaseEntity {

    @NotBlank(message = "Team name is required")
    @Size(min = 3, max = 120)
    @Column(name = "name", nullable = false, unique = true, length = 120)
    private String name;

    @NotBlank(message = "Short code is required")
    @Size(min = 2, max = 10)
    @Column(name = "short_code", nullable = false, length = 10)
    private String shortCode;

    @NotBlank(message = "Location is required")
    @Column(name = "location", nullable = false, length = 120)
    private String location;

    @Size(max = 80)
    @Column(name = "country", length = 80)
    private String country;

    @Size(max = 100)
    @Column(name = "coach_name", length = 100)
    private String coachName;

    @Size(max = 100)
    @Column(name = "captain_name", length = 100)
    private String captainName;

    @Size(max = 150)
    @Column(name = "home_ground", length = 150)
    private String homeGround;

    @NotBlank(message = "Playing format is required")
    @Column(name = "playing_format", nullable = false, length = 30)
    private String format;

    @Column(name = "category", length = 40)
    private String category;

    @Min(11)
    @Max(35)
    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity = 18;

    @Size(max = 600)
    @Column(name = "description", length = 600)
    private String description;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @ManyToOne
    @JoinColumn(name = "captain_user_id")
    private User captain;

    @ManyToOne
    @JoinColumn(name = "captain_player_id")
    private Player captainPlayer;

    @ManyToOne
    @JoinColumn(name = "vice_captain_player_id")
    private Player viceCaptainPlayer;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "currentTeam")
    private Set<Player> squadPlayers = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "team_players",
        joinColumns = @JoinColumn(name = "team_id"),
        inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private Set<Player> players = new HashSet<>();

    @ManyToMany(mappedBy = "teams")
    private Set<Tournament> tournaments = new HashSet<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCoachName() {
        return coachName;
    }

    public void setCoachName(String coachName) {
        this.coachName = coachName;
    }

    public String getCaptainName() {
        return captainName;
    }

    public void setCaptainName(String captainName) {
        this.captainName = captainName;
    }

    public String getHomeGround() {
        return homeGround;
    }

    public void setHomeGround(String homeGround) {
        this.homeGround = homeGround;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(Integer maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public User getCaptain() {
        return captain;
    }

    public void setCaptain(User captain) {
        this.captain = captain;
    }

    public Player getCaptainPlayer() {
        return captainPlayer;
    }

    public void setCaptainPlayer(Player captainPlayer) {
        this.captainPlayer = captainPlayer;
    }

    public Player getViceCaptainPlayer() {
        return viceCaptainPlayer;
    }

    public void setViceCaptainPlayer(Player viceCaptainPlayer) {
        this.viceCaptainPlayer = viceCaptainPlayer;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Set<Player> getSquadPlayers() {
        return squadPlayers;
    }

    public void setSquadPlayers(Set<Player> squadPlayers) {
        this.squadPlayers = squadPlayers;
    }

    public Set<Player> getPlayers() {
        return players;
    }

    public void setPlayers(Set<Player> players) {
        this.players = players;
    }

    public Set<Tournament> getTournaments() {
        return tournaments;
    }

    public void setTournaments(Set<Tournament> tournaments) {
        this.tournaments = tournaments;
    }

    public String getShortName() {
        return shortCode;
    }

    public void setShortName(String shortName) {
        this.shortCode = shortName;
    }

    public String getCity() {
        return location;
    }

    public void setCity(String city) {
        this.location = city;
    }
}

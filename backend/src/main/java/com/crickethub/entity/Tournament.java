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
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
    name = "tournaments",
    indexes = {
        @Index(name = "idx_tournament_name", columnList = "name"),
        @Index(name = "idx_tournament_status", columnList = "status")
    }
)
public class Tournament extends BaseEntity {

    @NotBlank(message = "Tournament name is required")
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "season", length = 30)
    private String season;

    @Column(name = "short_code", length = 6)
    private String shortCode;

    @NotBlank(message = "Organizer name is required")
    @Column(name = "organizer_name", nullable = false, length = 120)
    private String organizerName;

    @NotBlank(message = "Location is required")
    @Column(name = "location", nullable = false, length = 120)
    private String location;

    @NotNull(message = "Start date is required")
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @NotNull(message = "Registration deadline is required")
    @Column(name = "registration_deadline", nullable = false)
    private LocalDate registrationDeadline;

    @NotBlank(message = "Format is required")
    @Column(name = "match_format", nullable = false, length = 20)
    private String format;

    @NotBlank(message = "Tournament type is required")
    @Column(name = "tournament_type", nullable = false, length = 30)
    private String tournamentType;

    @Min(2)
    @Max(32)
    @Column(name = "max_teams", nullable = false)
    private Integer maxTeams = 8;

    @Column(name = "entry_fee", length = 60)
    private String entryFee;

    @Column(name = "contact_details", length = 180)
    private String contactDetails;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "Upcoming";

    @Column(name = "description", length = 600)
    private String description;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "venue_info", length = 300)
    private String venueInfo;

    @Column(name = "rules_summary", length = 1000)
    private String rulesSummary;

    @Column(name = "win_points", nullable = false)
    private Integer winPoints = 2;

    @Column(name = "tie_points", nullable = false)
    private Integer tiePoints = 1;

    @Column(name = "no_result_points", nullable = false)
    private Integer noResultPoints = 1;

    @Column(name = "loss_points", nullable = false)
    private Integer lossPoints = 0;

    @Column(name = "qualifiers_count", nullable = false)
    private Integer qualifiersCount = 4;

    @Column(name = "tie_breaker_rule", nullable = false, length = 30)
    private String tieBreakerRule = "NRR_THEN_WINS";

    @Column(name = "exclude_nr_from_nrr", nullable = false)
    private boolean excludeNoResultFromNrr = true;

    @ManyToOne
    @JoinColumn(name = "organizer_user_id")
    private User organizer;

    @ManyToMany
    @JoinTable(
        name = "tournament_teams",
        joinColumns = @JoinColumn(name = "tournament_id"),
        inverseJoinColumns = @JoinColumn(name = "team_id")
    )
    private Set<Team> teams = new HashSet<>();

    @OneToMany(mappedBy = "tournament")
    private Set<Match> matches = new HashSet<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getOrganizerName() {
        return organizerName;
    }

    public void setOrganizerName(String organizerName) {
        this.organizerName = organizerName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(LocalDate registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getTournamentType() {
        return tournamentType;
    }

    public void setTournamentType(String tournamentType) {
        this.tournamentType = tournamentType;
    }

    public Integer getMaxTeams() {
        return maxTeams;
    }

    public void setMaxTeams(Integer maxTeams) {
        this.maxTeams = maxTeams;
    }

    public String getEntryFee() {
        return entryFee;
    }

    public void setEntryFee(String entryFee) {
        this.entryFee = entryFee;
    }

    public String getContactDetails() {
        return contactDetails;
    }

    public void setContactDetails(String contactDetails) {
        this.contactDetails = contactDetails;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public String getVenueInfo() {
        return venueInfo;
    }

    public void setVenueInfo(String venueInfo) {
        this.venueInfo = venueInfo;
    }

    public String getRulesSummary() {
        return rulesSummary;
    }

    public void setRulesSummary(String rulesSummary) {
        this.rulesSummary = rulesSummary;
    }

    public Integer getWinPoints() {
        return winPoints;
    }

    public void setWinPoints(Integer winPoints) {
        this.winPoints = winPoints;
    }

    public Integer getTiePoints() {
        return tiePoints;
    }

    public void setTiePoints(Integer tiePoints) {
        this.tiePoints = tiePoints;
    }

    public Integer getNoResultPoints() {
        return noResultPoints;
    }

    public void setNoResultPoints(Integer noResultPoints) {
        this.noResultPoints = noResultPoints;
    }

    public Integer getLossPoints() {
        return lossPoints;
    }

    public void setLossPoints(Integer lossPoints) {
        this.lossPoints = lossPoints;
    }

    public Integer getQualifiersCount() {
        return qualifiersCount;
    }

    public void setQualifiersCount(Integer qualifiersCount) {
        this.qualifiersCount = qualifiersCount;
    }

    public String getTieBreakerRule() {
        return tieBreakerRule;
    }

    public void setTieBreakerRule(String tieBreakerRule) {
        this.tieBreakerRule = tieBreakerRule;
    }

    public boolean isExcludeNoResultFromNrr() {
        return excludeNoResultFromNrr;
    }

    public void setExcludeNoResultFromNrr(boolean excludeNoResultFromNrr) {
        this.excludeNoResultFromNrr = excludeNoResultFromNrr;
    }

    public Set<Team> getTeams() {
        return teams;
    }

    public void setTeams(Set<Team> teams) {
        this.teams = teams;
    }

    public Set<Match> getMatches() {
        return matches;
    }

    public void setMatches(Set<Match> matches) {
        this.matches = matches;
    }

    public User getOrganizer() {
        return organizer;
    }

    public void setOrganizer(User organizer) {
        this.organizer = organizer;
    }
}

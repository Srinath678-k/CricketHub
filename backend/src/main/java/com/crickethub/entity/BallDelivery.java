package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
    name = "ball_deliveries",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_innings_sequence", columnNames = {"innings_id", "sequence_number"}),
        @UniqueConstraint(name = "uk_innings_client_delivery", columnNames = {"innings_id", "client_delivery_id"})
    }
)
public class BallDelivery extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @Column(name = "ball_number", nullable = false)
    private Integer ballNumber;

    @ManyToOne
    @JoinColumn(name = "striker_id")
    private Player striker;

    @ManyToOne
    @JoinColumn(name = "non_striker_id")
    private Player nonStriker;

    @ManyToOne
    @JoinColumn(name = "bowler_id")
    private Player bowler;

    @Column(name = "runs_scored", nullable = false)
    private Integer runsScored = 0;

    @Column(name = "extra_type", nullable = false, length = 20)
    private String extraType = "NONE";

    @Column(name = "extra_runs", nullable = false)
    private Integer extraRuns = 0;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket = false;

    @Column(name = "wicket_type", length = 30)
    private String wicketType;

    @ManyToOne
    @JoinColumn(name = "dismissed_player_id")
    private Player dismissedPlayer;

    @ManyToOne
    @JoinColumn(name = "fielder_id")
    private Player fielder;

    @ManyToOne
    @JoinColumn(name = "run_out_assist_fielder_id")
    private Player assistFielder;

    @Column(name = "legal_delivery", nullable = false)
    private boolean legalDelivery = true;

    @Column(name = "commentary", nullable = false, length = 350)
    private String commentary;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt = Instant.now();

    @Column(name = "prev_over_runs", nullable = false)
    private Integer previousOverRuns = 0;

    @Column(name = "maiden_awarded", nullable = false)
    private boolean maidenAwarded = false;

    @Column(name = "client_delivery_id", length = 64)
    private String clientDeliveryId;

    public Innings getInnings() { return innings; }
    public void setInnings(Innings innings) { this.innings = innings; }

    public Integer getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(Integer sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public Integer getOverNumber() { return overNumber; }
    public void setOverNumber(Integer overNumber) { this.overNumber = overNumber; }

    public Integer getBallNumber() { return ballNumber; }
    public void setBallNumber(Integer ballNumber) { this.ballNumber = ballNumber; }

    public Player getStriker() { return striker; }
    public void setStriker(Player striker) { this.striker = striker; }

    public Player getNonStriker() { return nonStriker; }
    public void setNonStriker(Player nonStriker) { this.nonStriker = nonStriker; }

    public Player getBowler() { return bowler; }
    public void setBowler(Player bowler) { this.bowler = bowler; }

    public Integer getRunsScored() { return runsScored; }
    public void setRunsScored(Integer runsScored) { this.runsScored = runsScored; }

    public String getExtraType() { return extraType; }
    public void setExtraType(String extraType) { this.extraType = extraType; }

    public Integer getExtraRuns() { return extraRuns; }
    public void setExtraRuns(Integer extraRuns) { this.extraRuns = extraRuns; }

    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }

    public String getWicketType() { return wicketType; }
    public void setWicketType(String wicketType) { this.wicketType = wicketType; }

    public Player getDismissedPlayer() { return dismissedPlayer; }
    public void setDismissedPlayer(Player dismissedPlayer) { this.dismissedPlayer = dismissedPlayer; }

    public Player getFielder() { return fielder; }
    public void setFielder(Player fielder) { this.fielder = fielder; }

    public Player getAssistFielder() { return assistFielder; }
    public void setAssistFielder(Player assistFielder) { this.assistFielder = assistFielder; }

    public boolean isLegalDelivery() { return legalDelivery; }
    public void setLegalDelivery(boolean legalDelivery) { this.legalDelivery = legalDelivery; }

    public String getCommentary() { return commentary; }
    public void setCommentary(String commentary) { this.commentary = commentary; }

    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }

    public Integer getPreviousOverRuns() { return previousOverRuns; }
    public void setPreviousOverRuns(Integer previousOverRuns) { this.previousOverRuns = previousOverRuns; }

    public boolean isMaidenAwarded() { return maidenAwarded; }
    public void setMaidenAwarded(boolean maidenAwarded) { this.maidenAwarded = maidenAwarded; }

    public String getClientDeliveryId() { return clientDeliveryId; }
    public void setClientDeliveryId(String clientDeliveryId) { this.clientDeliveryId = clientDeliveryId; }
}

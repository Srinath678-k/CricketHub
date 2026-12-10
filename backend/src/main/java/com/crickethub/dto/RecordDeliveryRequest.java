package com.crickethub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RecordDeliveryRequest(
    @Min(0)
    @Max(6)
    Integer runsScored,

    String extraType, // NONE, WIDE, NO_BALL, BYE, LEG_BYE

    @Min(0)
    @Max(6)
    Integer extraRuns,

    boolean wicket,
    String wicketType, // BOWLED, CAUGHT, LBW, RUN_OUT, STUMPED, HIT_WICKET
    Long dismissedPlayerId,
    Long nextBatterId,
    Long nextBowlerId,
    Integer expectedSequenceNumber,
    String commentary,
    Long fielderId,
    Long assistFielderId,
    String clientDeliveryId
) {
    public RecordDeliveryRequest(
        Integer runsScored,
        String extraType,
        Integer extraRuns,
        boolean wicket,
        String wicketType,
        Long dismissedPlayerId,
        Long nextBatterId,
        Long nextBowlerId,
        Integer expectedSequenceNumber,
        String commentary
    ) {
        this(
            runsScored, extraType, extraRuns, wicket, wicketType,
            dismissedPlayerId, nextBatterId, nextBowlerId, expectedSequenceNumber, commentary,
            null, null, null
        );
    }

    public RecordDeliveryRequest(
        Integer runsScored,
        String extraType,
        Integer extraRuns,
        boolean wicket,
        String wicketType,
        Long dismissedPlayerId,
        Long nextBatterId,
        Long nextBowlerId,
        Integer expectedSequenceNumber,
        String commentary,
        Long fielderId,
        Long assistFielderId
    ) {
        this(
            runsScored, extraType, extraRuns, wicket, wicketType,
            dismissedPlayerId, nextBatterId, nextBowlerId, expectedSequenceNumber, commentary,
            fielderId, assistFielderId, null
        );
    }
}

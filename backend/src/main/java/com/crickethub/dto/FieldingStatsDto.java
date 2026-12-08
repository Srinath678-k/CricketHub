package com.crickethub.dto;

public record FieldingStatsDto(
    boolean available,
    Integer catches,
    Integer runOuts,
    Integer stumpings,
    String note
) {
    public static FieldingStatsDto available(int catches, int runOuts, int stumpings, boolean partial) {
        return new FieldingStatsDto(
            true,
            catches,
            runOuts,
            stumpings,
            partial
                ? "Calculated from attributed wicket deliveries; some historical dismissals lack fielder attribution."
                : "Calculated from persisted wicket fielder attributions."
        );
    }

    public static FieldingStatsDto unavailable() {
        return new FieldingStatsDto(
            false,
            null,
            null,
            null,
            "Individual fielder attribution (catches, run-outs, stumpings) is not recorded on delivery records in the current schema."
        );
    }
}

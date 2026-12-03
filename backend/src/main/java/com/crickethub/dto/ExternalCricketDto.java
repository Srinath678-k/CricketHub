package com.crickethub.dto;

import java.time.Instant;
import java.util.List;

public class ExternalCricketDto {

    public record ExternalStatusDto(
        boolean configured,
        String provider,
        String message,
        int cacheTtlSeconds,
        Instant lastUpdatedAt
    ) {
    }

    public record ExternalFeedResponse<T>(
        boolean configured,
        String source,
        String provider,
        String message,
        Instant lastUpdatedAt,
        List<T> items
    ) {
    }

    public record ExternalScoreDto(
        int r,
        int w,
        double o,
        String inning
    ) {
    }

    public record ExternalMatchDto(
        String externalId,
        String source,
        String name,
        String matchType,
        String status,
        String venue,
        String date,
        List<String> teams,
        List<ExternalScoreDto> scores,
        String seriesId,
        boolean matchStarted,
        boolean matchEnded
    ) {
    }

    public record ExternalSeriesDto(
        String externalId,
        String source,
        String name,
        String startDate,
        String endDate,
        int odi,
        int t20,
        int test,
        int matches
    ) {
    }

    public record ExternalPlayerDto(
        String externalId,
        String source,
        String name,
        String country
    ) {
    }

    public record ExternalScorecardDto(
        boolean configured,
        String source,
        String externalId,
        String name,
        String status,
        String venue,
        List<ExternalScoreDto> scores,
        Object rawScorecard,
        String message,
        Instant lastUpdatedAt
    ) {
    }
}

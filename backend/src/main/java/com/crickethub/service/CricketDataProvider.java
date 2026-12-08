package com.crickethub.service;

import com.crickethub.dto.ExternalCricketDto.ExternalFeedResponse;
import com.crickethub.dto.ExternalCricketDto.ExternalMatchDto;
import com.crickethub.dto.ExternalCricketDto.ExternalPlayerDto;
import com.crickethub.dto.ExternalCricketDto.ExternalScorecardDto;
import com.crickethub.dto.ExternalCricketDto.ExternalSeriesDto;
import com.crickethub.dto.ExternalCricketDto.ExternalStatusDto;

/**
 * Provider abstraction for external cricket data feeds, strictly isolated from
 * CricketHub's internal Match, Innings, BallDelivery, and Player statistics.
 */
public interface CricketDataProvider {

    boolean isConfigured();

    ExternalStatusDto getStatus();

    ExternalFeedResponse<ExternalMatchDto> getLiveMatches();

    ExternalFeedResponse<ExternalMatchDto> getUpcomingMatches();

    ExternalFeedResponse<ExternalMatchDto> getMatches();

    ExternalScorecardDto getMatchScorecard(String externalId);

    ExternalFeedResponse<ExternalSeriesDto> getSeries();

    ExternalFeedResponse<ExternalPlayerDto> searchPlayers(String search);
}

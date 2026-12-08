package com.crickethub.service;

import com.crickethub.dto.ExternalCricketDto.ExternalFeedResponse;
import com.crickethub.dto.ExternalCricketDto.ExternalMatchDto;
import com.crickethub.dto.ExternalCricketDto.ExternalPlayerDto;
import com.crickethub.dto.ExternalCricketDto.ExternalScoreDto;
import com.crickethub.dto.ExternalCricketDto.ExternalScorecardDto;
import com.crickethub.dto.ExternalCricketDto.ExternalSeriesDto;
import com.crickethub.dto.ExternalCricketDto.ExternalStatusDto;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExternalCricketApiService implements CricketDataProvider {

    private static final Logger log = LoggerFactory.getLogger(ExternalCricketApiService.class);
    private static final String PROVIDER_NAME = "CricketData.org (CricAPI)";
    private static final String UNCONFIGURED_MSG =
        "External cricket data is not configured. Set CRICKET_API_KEY in backend environment variables to enable REAL live cricket feeds.";

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;
    private final int cacheTtlSeconds;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public ExternalCricketApiService(
        @Value("${app.cricket-api.base-url:https://api.cricapi.com/v1}") String baseUrl,
        @Value("${app.cricket-api.key:}") String apiKey,
        @Value("${app.cricket-api.cache-ttl-seconds:120}") int cacheTtlSeconds
    ) {
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "https://api.cricapi.com/v1";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.cacheTtlSeconds = Math.max(30, cacheTtlSeconds);

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(8000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    @Override
    public ExternalStatusDto getStatus() {
        return new ExternalStatusDto(
            isConfigured(),
            PROVIDER_NAME,
            isConfigured()
                ? "External cricket API configured with " + cacheTtlSeconds + "s response caching."
                : UNCONFIGURED_MSG,
            cacheTtlSeconds,
            Instant.now()
        );
    }

    @Override
    public ExternalFeedResponse<ExternalMatchDto> getLiveMatches() {
        return fetchMatchList("/currentMatches", "live-matches");
    }

    @Override
    public ExternalFeedResponse<ExternalMatchDto> getUpcomingMatches() {
        ExternalFeedResponse<ExternalMatchDto> all = getMatches();
        if (!all.configured()) {
            return all;
        }
        List<ExternalMatchDto> upcoming = all.items().stream()
            .filter(m -> !m.matchStarted() && !m.matchEnded())
            .toList();
        return new ExternalFeedResponse<>(
            all.configured(),
            all.source(),
            all.provider(),
            all.message(),
            all.lastUpdatedAt(),
            upcoming
        );
    }

    @Override
    public ExternalFeedResponse<ExternalMatchDto> getMatches() {
        return fetchMatchList("/matches", "all-matches");
    }

    @Override
    public ExternalFeedResponse<ExternalSeriesDto> getSeries() {
        if (!isConfigured()) {
            return unconfiguredFeed();
        }
        try {
            CachedResult result = getJsonCached("series", "/series", Map.of("offset", "0"));
            List<ExternalSeriesDto> items = new ArrayList<>();
            JsonNode data = result.payload().path("data");
            if (data.isArray()) {
                for (JsonNode n : data) {
                    items.add(new ExternalSeriesDto(
                        n.path("id").asText(""),
                        "REAL",
                        n.path("name").asText("Series"),
                        n.path("startDate").asText(""),
                        n.path("endDate").asText(""),
                        n.path("odi").asInt(0),
                        n.path("t20").asInt(0),
                        n.path("test").asInt(0),
                        n.path("matches").asInt(0)
                    ));
                }
            }
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, result.warning(), result.fetchedAt(), items);
        } catch (ProviderUnavailableException ex) {
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, ex.getMessage(), Instant.now(), List.of());
        }
    }

    @Override
    public ExternalFeedResponse<ExternalPlayerDto> searchPlayers(String search) {
        if (!isConfigured()) {
            return unconfiguredFeed();
        }
        try {
            Map<String, String> params = (search != null && !search.isBlank())
                ? Map.of("search", search.trim(), "offset", "0")
                : Map.of("offset", "0");
            String cacheKey = "players:" + (search != null ? search.trim().toLowerCase() : "");
            CachedResult result = getJsonCached(cacheKey, "/players", params);
            List<ExternalPlayerDto> items = new ArrayList<>();
            JsonNode data = result.payload().path("data");
            if (data.isArray()) {
                for (JsonNode n : data) {
                    items.add(new ExternalPlayerDto(
                        n.path("id").asText(""),
                        "REAL",
                        n.path("name").asText("Player"),
                        n.path("country").asText("")
                    ));
                }
            }
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, result.warning(), result.fetchedAt(), items);
        } catch (ProviderUnavailableException ex) {
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, ex.getMessage(), Instant.now(), List.of());
        }
    }

    @Override
    public ExternalScorecardDto getMatchScorecard(String externalId) {
        if (!isConfigured()) {
            return new ExternalScorecardDto(false, "UNCONFIGURED", externalId, null, null, null, List.of(), null, UNCONFIGURED_MSG, Instant.now());
        }
        try {
            CachedResult result = getJsonCached("scorecard:" + externalId, "/match_scorecard", Map.of("id", externalId));
            JsonNode data = result.payload().path("data");
            List<ExternalScoreDto> scores = parseScores(data.path("score"));
            return new ExternalScorecardDto(
                true,
                "REAL",
                externalId,
                data.path("name").asText(""),
                data.path("status").asText(""),
                data.path("venue").asText(""),
                scores,
                data.path("scorecard"),
                result.warning(),
                result.fetchedAt()
            );
        } catch (ProviderUnavailableException ex) {
            return new ExternalScorecardDto(true, "REAL", externalId, null, null, null, List.of(), null, ex.getMessage(), Instant.now());
        }
    }

    public void clearCache() {
        cache.clear();
    }

    private ExternalFeedResponse<ExternalMatchDto> fetchMatchList(String endpoint, String cacheKey) {
        if (!isConfigured()) {
            return unconfiguredFeed();
        }
        try {
            CachedResult result = getJsonCached(cacheKey, endpoint, Map.of("offset", "0"));
            List<ExternalMatchDto> items = new ArrayList<>();
            JsonNode data = result.payload().path("data");
            if (data.isArray()) {
                for (JsonNode n : data) {
                    List<String> teams = new ArrayList<>();
                    if (n.path("teams").isArray()) {
                        n.path("teams").forEach(t -> teams.add(t.asText("")));
                    }
                    items.add(new ExternalMatchDto(
                        n.path("id").asText(""),
                        "REAL",
                        n.path("name").asText("Cricket Match"),
                        n.path("matchType").asText(""),
                        n.path("status").asText(""),
                        n.path("venue").asText(""),
                        n.path("date").asText(""),
                        teams,
                        parseScores(n.path("score")),
                        n.path("series_id").asText(""),
                        n.path("matchStarted").asBoolean(false),
                        n.path("matchEnded").asBoolean(false)
                    ));
                }
            }
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, result.warning(), result.fetchedAt(), items);
        } catch (ProviderUnavailableException ex) {
            return new ExternalFeedResponse<>(true, "REAL", PROVIDER_NAME, ex.getMessage(), Instant.now(), List.of());
        }
    }

    private List<ExternalScoreDto> parseScores(JsonNode scoreNode) {
        List<ExternalScoreDto> scores = new ArrayList<>();
        if (scoreNode != null && scoreNode.isArray()) {
            for (JsonNode s : scoreNode) {
                scores.add(new ExternalScoreDto(
                    s.path("r").asInt(0),
                    s.path("w").asInt(0),
                    s.path("o").asDouble(0.0),
                    s.path("inning").asText("")
                ));
            }
        }
        return scores;
    }

    protected CachedResult getJsonCached(String cacheKey, String path, Map<String, String> params) {
        Instant now = Instant.now();
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && cached.expiresAt().isAfter(now)) {
            return new CachedResult(cached.payload(), cached.fetchedAt(), null);
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + path)
            .queryParam("apikey", apiKey);
        params.forEach(builder::queryParam);
        String url = builder.toUriString();

        try {
            JsonNode root = restClient.get().uri(url).retrieve().body(JsonNode.class);
            if (root == null) {
                throw new ProviderUnavailableException("External cricket provider returned an empty response.");
            }
            String status = root.path("status").asText("");
            if ("failure".equalsIgnoreCase(status)) {
                String reason = root.path("reason").asText("External cricket provider rejected the request.");
                log.warn("External cricket API failure on {}: {}", path, reason);
                throw new ProviderUnavailableException(reason);
            }
            cache.put(cacheKey, new CacheEntry(root, now, now.plusSeconds(cacheTtlSeconds)));
            return new CachedResult(root, now, null);
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("External cricket API rate limit hit on {}", path);
            if (cached != null) {
                return new CachedResult(cached.payload(), cached.fetchedAt(), "Showing stale cached data: external API rate limit reached.");
            }
            throw new ProviderUnavailableException("External cricket API rate limit reached. Please retry shortly.");
        } catch (HttpClientErrorException ex) {
            log.warn("External cricket API HTTP {} on {}", ex.getStatusCode().value(), path);
            if (cached != null) {
                return new CachedResult(cached.payload(), cached.fetchedAt(), "Showing stale cached data: provider returned HTTP " + ex.getStatusCode().value());
            }
            throw new ProviderUnavailableException("External cricket provider returned HTTP " + ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            log.warn("External cricket API timeout or network error on {}", path);
            if (cached != null) {
                return new CachedResult(cached.payload(), cached.fetchedAt(), "Showing stale cached data: external provider timed out or is unreachable.");
            }
            throw new ProviderUnavailableException("External cricket provider timed out or is unreachable.");
        }
    }

    private <T> ExternalFeedResponse<T> unconfiguredFeed() {
        return new ExternalFeedResponse<>(false, "UNCONFIGURED", PROVIDER_NAME, UNCONFIGURED_MSG, Instant.now(), List.of());
    }

    private record CacheEntry(JsonNode payload, Instant fetchedAt, Instant expiresAt) {}

    protected record CachedResult(JsonNode payload, Instant fetchedAt, String warning) {}

    private static class ProviderUnavailableException extends RuntimeException {
        ProviderUnavailableException(String message) {
            super(message);
        }
    }
}

package locationanalyzer.service;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.GooglePlacesResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.Duration;

/**
 * Service for interacting with Google Maps Places API.
 * Provides methods to search for nearby places using various criteria.
 */
@Service
@Slf4j
public class GoogleMapsService {

    private final WebClient webClient;
    private final LocationAnalyzerProperties properties;

    /**
     * Creates Google Maps service with configured WebClient.
     *
     * @param googleMapsWebClient configured WebClient for Google Maps API
     * @param properties application configuration properties
     */
    public GoogleMapsService(@Qualifier("googleMapsWebClient") WebClient googleMapsWebClient,
                             LocationAnalyzerProperties properties) {
        this.webClient = googleMapsWebClient;
        this.properties = properties;
    }

    /**
     * Searches for nearby places using Google Maps Places API.
     *
     * @param lat center latitude for search
     * @param lng center longitude for search
     * @param radiusKm search radius in kilometers
     * @param keyword search keyword
     * @param type place type filter
     * @return reactive stream with search results
     */
    public Mono<GooglePlacesResponse> searchNearbyPlaces(double lat, double lng, double radiusKm, String keyword, String type) {
        log.info("Searching for places: keyword={}, type={}, radius={}km", keyword, type, radiusKm);

        return webClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/place/nearbysearch/json")
                            .queryParam("location", lat + "," + lng)
                            .queryParam("radius", (int)(radiusKm * 1000))
                            .queryParam("keyword", keyword)
                            .queryParam("key", properties.getGoogleMapsApiKey());

                    // Only add type filter if it's specific enough
                    if (!type.equals("establishment")) {
                        builder = builder.queryParam("type", type);
                    }

                    return builder.build();
                })
                .retrieve()
                .bodyToMono(GooglePlacesResponse.class)
                .doOnNext(response -> logSearchResults(response, keyword))
                .timeout(Duration.ofSeconds(properties.getGoogleMapsTimeoutSeconds()))
                .doOnSuccess(response -> log.debug("Completed search for keyword: {}", keyword))
                .doOnError(error -> log.error("Error searching places for keyword {}: {}", keyword, error.getMessage()))
                .onErrorReturn(createEmptyResponse());
    }

    /**
     * Logs search results for debugging purposes.
     *
     * @param response Google Maps API response
     * @param keyword search keyword used
     */
    private void logSearchResults(GooglePlacesResponse response, String keyword) {
        if (response != null) {
            log.info("📊 Google Maps Status: {} for keyword '{}'", response.getStatus(), keyword);
            int resultCount = response.getResults() != null ? response.getResults().size() : 0;
            log.info("📊 Found {} places for keyword '{}'", resultCount, keyword);

            if (resultCount > 0) {
                // Log first few place names for debugging
                response.getResults().stream()
                        .limit(3)
                        .forEach(place -> log.info("📍 Found: {} ({})",
                                place.getName(),
                                place.getTypes() != null ? String.join(", ", place.getTypes()) : "no types"));
            } else {
                logSearchStatus(response.getStatus(), keyword);
            }
        } else {
            log.error("❌ Null response from Google Maps API for keyword: {}", keyword);
        }
    }

    /**
     * Logs specific Google Maps API status messages.
     *
     * @param status API response status
     * @param keyword search keyword
     */
    private void logSearchStatus(String status, String keyword) {
        switch (status) {
            case "ZERO_RESULTS" -> log.warn("⚠️ Google Maps returned ZERO_RESULTS for '{}'", keyword);
            case "OVER_QUERY_LIMIT" -> log.error("❌ Google Maps quota exceeded!");
            case "REQUEST_DENIED" -> log.error("❌ Google Maps request denied - check API key");
            default -> log.debug("Google Maps status: {} for keyword: {}", status, keyword);
        }
    }

    /**
     * Creates an empty response for error scenarios.
     *
     * @return empty GooglePlacesResponse with error status
     */
    private GooglePlacesResponse createEmptyResponse() {
        GooglePlacesResponse response = new GooglePlacesResponse();
        response.setResults(java.util.Collections.emptyList());
        response.setStatus("ERROR");
        return response;
    }
}
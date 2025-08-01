package locationanalyzer.service;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.GooglePlacesResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.Duration;

@Service
@Slf4j
public class GoogleMapsService {

    private final WebClient webClient;
    private final LocationAnalyzerProperties properties;

    public GoogleMapsService(@Qualifier("googleMapsWebClient") WebClient googleMapsWebClient,
                             LocationAnalyzerProperties properties) {
        this.webClient = googleMapsWebClient;
        this.properties = properties;
    }

    public Mono<GooglePlacesResponse> searchNearbyPlaces(double lat, double lng, double radiusKm, String keyword, String type) {
        log.info("Searching for places: keyword={}, type={}, radius={}km", keyword, type, radiusKm);

        // Create more permissive search - remove type filter for better results
        return webClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/place/nearbysearch/json")
                            .queryParam("location", lat + "," + lng)
                            .queryParam("radius", (int)(radiusKm * 1000))
                            .queryParam("keyword", keyword)
                            .queryParam("key", properties.getGoogleMapsApiKey());

                    // Only add type if it's not too restrictive
                    if (!type.equals("establishment")) {
                        builder = builder.queryParam("type", type);
                    }

                    return builder.build();
                })
                .retrieve()
                .bodyToMono(GooglePlacesResponse.class)
                .doOnNext(response -> {
                    // Enhanced debugging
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
                        } else if ("ZERO_RESULTS".equals(response.getStatus())) {
                            log.warn("⚠️ Google Maps returned ZERO_RESULTS for '{}'", keyword);
                        } else if ("OVER_QUERY_LIMIT".equals(response.getStatus())) {
                            log.error("❌ Google Maps quota exceeded!");
                        } else if ("REQUEST_DENIED".equals(response.getStatus())) {
                            log.error("❌ Google Maps request denied - check API key");
                        }
                    } else {
                        log.error("❌ Null response from Google Maps API for keyword: {}", keyword);
                    }
                })
                .timeout(Duration.ofSeconds(properties.getGoogleMapsTimeoutSeconds()))
                .doOnSuccess(response -> log.debug("Completed search for keyword: {}", keyword))
                .doOnError(error -> log.error("Error searching places for keyword {}: {}", keyword, error.getMessage()))
                .onErrorReturn(createEmptyResponse()); // Return empty response instead of failing
    }

    private GooglePlacesResponse createEmptyResponse() {
        GooglePlacesResponse response = new GooglePlacesResponse();
        response.setResults(java.util.Collections.emptyList());
        response.setStatus("ERROR");
        return response;
    }
}
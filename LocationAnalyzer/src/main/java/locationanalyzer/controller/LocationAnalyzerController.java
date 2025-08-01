package locationanalyzer.controller;

import locationanalyzer.dto.GooglePlacesResponse;
import locationanalyzer.dto.LocationAnalysisRequest;
import locationanalyzer.dto.LocationAnalysisResponse;
import locationanalyzer.dto.OfficeDetail;
import locationanalyzer.service.DistanceCalculationService;
import locationanalyzer.service.GoogleMapsService;
import locationanalyzer.service.LocationAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import locationanalyzer.service.mapper.PlaceMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/locationAnalyzer")
@Slf4j
@RequiredArgsConstructor
public class LocationAnalyzerController {

    private static final String API_VERSION = "1.0.0";
    private static final String SERVICE_NAME = "LocationAnalyzer API";
    private static final String ENDPOINT_BASE = "localhost:8084/locationAnalyzer/api/v1";

    private final LocationAnalysisService locationAnalysisService;

    @PostMapping("/analyze")
    public Mono<ResponseEntity<LocationAnalysisResponse>> analyzeLocation(
            @Valid @RequestBody LocationAnalysisRequest request) {

        log.info("Received location analysis request: lat={}, lng={}, radius={}km",
                request.getLatitude(), request.getLongitude(), request.getRadiusKm());

        return locationAnalysisService.analyzeLocation(request)
                .map(response -> {
                    // Updated to access fields directly instead of through getOfficeAnalysis()
                    log.info("Location analysis completed successfully. Found {} offices, {} total employees",
                            response.getTotalOffices(),
                            response.getTotalEstimatedEmployees());
                    return ResponseEntity.ok(response);
                })
                .doOnError(error -> log.error("Error during location analysis: {}", error.getMessage()));
    }

    @RestController
    @RequestMapping("/locationAnalyzer/debug")
    @RequiredArgsConstructor
    public static class DebugController {

        private final GoogleMapsService googleMapsService;
        private final PlaceMapper placeMapper;
        private final DistanceCalculationService distanceService;

        @GetMapping("/raw-response")
        public Mono<GooglePlacesResponse> getRawGoogleMapsResponse() {
            // Test with SCBD coordinates and office keyword
            return googleMapsService.searchNearbyPlaces(-6.227, 106.8089, 1.5, "office", "establishment");
        }

        @GetMapping("/mapped-places")
        public Mono<List<OfficeDetail>> getMappedPlaces() {
            return googleMapsService.searchNearbyPlaces(-6.227, 106.8089, 1.5, "office", "establishment")
                    .map(response -> {
                        if (response == null || response.getResults() == null) {
                            return Collections.emptyList();
                        }

                        return response.getResults().stream()
                                .peek(place -> System.out.println("🔍 Processing place: " + place.getName()))
                                .filter(place -> {
                                    boolean withinRadius = distanceService.isWithinRadius(-6.227, 106.8089,
                                            place.getGeometry().getLocation().getLat(),
                                            place.getGeometry().getLocation().getLng(), 1.5);
                                    System.out.println("📍 " + place.getName() + " within radius: " + withinRadius);
                                    return withinRadius;
                                })
                                .map(place -> {
                                    OfficeDetail detail = placeMapper.toOfficeDetail(place, -6.227, 106.8089);
                                    System.out.println("🏢 Mapped to: " + detail.getName() + " - " + detail.getBuildingType());
                                    return detail;
                                })
                                .collect(Collectors.toList());
                    });
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Location Analyzer API is running");
    }
}
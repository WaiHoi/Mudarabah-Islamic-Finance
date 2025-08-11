package locationanalyzer.controller;

import locationanalyzer.dto.LocationAnalysisRequest;
import locationanalyzer.dto.LocationAnalysisResponse;
import locationanalyzer.service.LocationAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * REST controller for location analysis operations.
 * Provides endpoints for analyzing market potential in specific geographic areas.
 */
@RestController
@RequestMapping("/locationAnalyzer")
@Slf4j
@RequiredArgsConstructor
public class LocationAnalyzerController {

    private static final String API_VERSION = "1.0.0";
    private static final String SERVICE_NAME = "LocationAnalyzer API";
    private static final String ENDPOINT_BASE = "localhost:8080/locationAnalyzer/api/v1";

    private final LocationAnalysisService locationAnalysisService;

    /**
     * Analyzes market potential for a given location and radius.
     *
     * @param request location analysis request with coordinates and radius
     * @return reactive response with comprehensive market analysis
     */
    @PostMapping("/analyze")
    public Mono<ResponseEntity<LocationAnalysisResponse>> analyzeLocation(
            @Valid @RequestBody LocationAnalysisRequest request) {

        log.info("Received location analysis request: lat={}, lng={}, radius={}km",
                request.getLatitude(), request.getLongitude(), request.getRadiusKm());

        return locationAnalysisService.analyzeLocation(request)
                .map(response -> {
                    log.info("Location analysis completed successfully. Found {} offices, {} total employees",
                            response.getTotalOffices(),
                            response.getTotalEstimatedEmployees());
                    return ResponseEntity.ok(response);
                })
                .doOnError(error -> log.error("Error during location analysis: {}", error.getMessage()));
    }

    /**
     * Health check endpoint to verify service availability.
     *
     * @return simple status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Location Analyzer API is running");
    }
}
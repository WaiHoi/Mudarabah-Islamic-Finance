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

@RestController
@RequestMapping("/locationAnalyzer")
@Slf4j
@RequiredArgsConstructor
public class LocationAnalyzerController {

    private static final String API_VERSION = "1.0.0";
    private static final String SERVICE_NAME = "LocationAnalyzer API";
    private static final String ENDPOINT_BASE = "localhost:8080/locationAnalyzer/api/v1";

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

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Location Analyzer API is running");
    }
}
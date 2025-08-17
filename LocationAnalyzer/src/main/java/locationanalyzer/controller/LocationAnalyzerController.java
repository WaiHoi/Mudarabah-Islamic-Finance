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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ExampleObject;

// REST controller for location analysis operations
@RestController
@RequestMapping("/locationAnalyzer")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "LocationAnalyzer", description = "APIs for analyzing market potential in geographic areas")
public class LocationAnalyzerController {

    private static final String API_VERSION = "1.0.0";
    private static final String SERVICE_NAME = "LocationAnalyzer API";
    private static final String ENDPOINT_BASE = "localhost:8080/locationAnalyzer/api/v1";

    private final LocationAnalysisService locationAnalysisService;

    // Analyzes market potential for a given location and radius
    @PostMapping("/analyze")
    @Operation(
            summary = "Analyze market potential",
            description = "Analyzes market potential and competition for a specific location and radius",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Location analysis request parameters",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LocationAnalysisRequest.class),
                            examples = @ExampleObject(
                                    name = "Jakarta Request Example",
                                    description = "Sample request for Jakarta area analysis",
                                    value = """
                    {
                      "latitude": -6.2088,
                      "longitude": 106.8456,
                      "radiusKm": 0.1,
                      "includeCompetition": true
                    }
                    """
                            )
                    )
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Analysis completed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LocationAnalysisResponse.class),
                            examples = @ExampleObject(
                                    name = "Jakarta Analysis Example",
                                    description = "Sample analysis for Jakarta area with 7 offices and 2 food establishments",
                                    value = """
                        {
                          "latitude": -6.2088,
                          "longitude": 106.8456,
                          "radiusKm": 0.1,
                          "totalOffices": 7,
                          "totalEstimatedEmployees": 350,
                          "officesByType": {
                            "standard_office": {
                              "count": 7,
                              "totalEmployees": 350
                            }
                          },
                          "officeDetails": [
                            {
                              "name": "Kantor Pos Jakarta Timur Halim Airport",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 3.9,
                              "distanceKm": 0,
                              "latitude": -6.208762999999999,
                              "longitude": 106.845599
                            },
                            {
                              "name": "USAHA BARU SANITARY",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 4.5,
                              "distanceKm": 0.05,
                              "latitude": -6.208733,
                              "longitude": 106.8451552
                            },
                            {
                              "name": "PT. Membangun Abadi Semesta",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 5,
                              "distanceKm": 0.08,
                              "latitude": -6.2091308,
                              "longitude": 106.8449589
                            },
                            {
                              "name": "Pos Polisi Pasar Rumput",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 4,
                              "distanceKm": 0.06,
                              "latitude": -6.2090763,
                              "longitude": 106.8451793
                            },
                            {
                              "name": "Switz Bell Hotel And Resto",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 1,
                              "distanceKm": 0.1,
                              "latitude": -6.2093953,
                              "longitude": 106.8449429
                            },
                            {
                              "name": "KANTOR LIKEE",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 1,
                              "distanceKm": 0.1,
                              "latitude": -6.2079368,
                              "longitude": 106.8456851
                            },
                            {
                              "name": "PT. Toyo Asahi Motor",
                              "address": "",
                              "estimatedEmployees": 50,
                              "buildingType": "standard_office",
                              "rating": 2,
                              "distanceKm": 0.09,
                              "latitude": -6.209304599999999,
                              "longitude": 106.844987
                            }
                          ],
                          "estimatedDailyMealDemand": 210,
                          "potentialMarketSizeLow": 17,
                          "potentialMarketSizeMedium": 35,
                          "potentialMarketSizeHigh": 70,
                          "competitionDensity": 0.29,
                          "employeesPerOffice": 50,
                          "totalFoodEstablishments": 2,
                          "competitionByCuisine": {
                            "Mixed/Other": {
                              "count": 2,
                              "avgRating": 4.8,
                              "avgPriceLevel": 0,
                              "types": {
                                "restaurant": 2
                              }
                            }
                          },
                          "foodEstablishments": [
                            {
                              "name": "Ayam Krenyess \\"Extra Rempah\\"",
                              "address": "",
                              "cuisineType": "Mixed/Other",
                              "establishmentType": "restaurant",
                              "rating": 4.5,
                              "priceLevel": 0,
                              "distanceKm": 0,
                              "latitude": -6.208763299999999,
                              "longitude": 106.8455989
                            },
                            {
                              "name": "KETOPRAK CAK ROHMAN",
                              "address": "",
                              "cuisineType": "Mixed/Other",
                              "establishmentType": "restaurant",
                              "rating": 5,
                              "priceLevel": 0,
                              "distanceKm": 0.09,
                              "latitude": -6.208243700000001,
                              "longitude": 106.8461586
                            }
                          ],
                          "marketSaturation": "Medium",
                          "marketPotential": "Medium",
                          "recommendedDailyTarget": 35
                        }
                        """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Invalid Request Parameters",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LocationAnalysisResponse.class),
                            examples = @ExampleObject(
                                    name = "Error Response Example",
                                    description = "Sample error response for internal server errors",
                                    value = """
                                            {
                                              "error": "INTERNAL_ERROR",
                                              "message": "An unexpected error occurred. Please try again later.",
                                              "status": 500,
                                              "timestamp": 1755358248806
                                            }
                                    """
                            )
                    )
            )
    })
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

    // Health check endpoint to verify service availability
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Verifies that the Location Analyzer API is running")
    @ApiResponse(responseCode = "200", description = "Service is healthy")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Location Analyzer API is running");
    }
}
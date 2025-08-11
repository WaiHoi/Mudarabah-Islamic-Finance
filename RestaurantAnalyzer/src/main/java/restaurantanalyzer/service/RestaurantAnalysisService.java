package restaurantanalyzer.service;

import restaurantanalyzer.model.PlaceDetails;
import restaurantanalyzer.model.RestaurantAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Main orchestration service for restaurant analysis operations.
 * Coordinates the complete analysis workflow including URL parsing,
 * place details retrieval, halal analysis, and chef evaluation.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@Service
public class RestaurantAnalysisService {

    /**
     * Logger for restaurant analysis operations.
     */
    private static final Logger logger = LoggerFactory.getLogger(RestaurantAnalysisService.class);

    /**
     * Service for parsing Google Maps URLs and extracting place identifiers.
     */
    @Autowired
    private GoogleMapsUrlParser urlParser;

    /**
     * Client for fetching place details from Google Places API.
     */
    @Autowired
    private GooglePlacesClient placesClient;

    /**
     * Service for analyzing halal status and cuisine type.
     */
    @Autowired
    private HalalAnalyzer halalAnalyzer;

    /**
     * Service for evaluating chef complexity and skill requirements.
     */
    @Autowired
    private ChefEvaluationService chefEvaluationService;

    /**
     * Performs comprehensive analysis of a restaurant from a Google Maps URL.
     * Orchestrates the complete workflow: URL parsing, place details fetching,
     * halal status analysis, and chef complexity evaluation.
     *
     * @param googleMapsUrl The Google Maps URL of the restaurant to analyze
     * @return RestaurantAnalysisResult containing all analysis results or error information
     */
    public RestaurantAnalysisResult analyzeRestaurant(String googleMapsUrl) {
        RestaurantAnalysisResult result = new RestaurantAnalysisResult();

        try {
            logger.info("Starting restaurant analysis for URL: {}", googleMapsUrl);

            // Extract and validate Place ID
            String placeId = urlParser.extractPlaceId(googleMapsUrl);
            if (placeId == null || !urlParser.isValidPlaceId(placeId)) {
                return createErrorResult("Could not extract valid place information from the provided Google Maps URL");
            }

            // Fetch place details
            PlaceDetails placeDetails = placesClient.getPlaceDetails(placeId);
            if (placeDetails == null) {
                return createErrorResult("Could not fetch restaurant details from Google Places API");
            }

            result.setRestaurantInfo(placeDetails);
            logger.info("Restaurant: {}", placeDetails.getName());

            // Perform halal analysis
            result.setHalalAnalysis(halalAnalyzer.analyzeHalalStatus(placeDetails));

            // Perform chef complexity evaluation
            result.setChefEvaluation(chefEvaluationService.evaluateChefComplexity(placeDetails));

            logger.info("Chef Evaluation: {} complexity, requires {}",
                    result.getChefEvaluation().getOverallComplexity(),
                    result.getChefEvaluation().getChefLevelRequired());

            result.setSuccess(true);
            result.setMessage("Restaurant analysis completed successfully");
            return result;

        } catch (Exception e) {
            logger.error("Error during restaurant analysis: {}", e.getMessage(), e);
            return createErrorResult("Restaurant analysis failed: " + e.getMessage());
        }
    }

    /**
     * Creates an error result object for failed analysis operations.
     *
     * @param message The error message describing what went wrong
     * @return RestaurantAnalysisResult marked as failed with the error message
     */
    private RestaurantAnalysisResult createErrorResult(String message) {
        RestaurantAnalysisResult result = new RestaurantAnalysisResult();
        result.setSuccess(false);
        result.setMessage(message);
        return result;
    }
}
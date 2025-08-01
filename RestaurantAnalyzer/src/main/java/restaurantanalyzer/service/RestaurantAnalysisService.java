package restaurantanalyzer.service;

import restaurantanalyzer.model.PlaceDetails;
import restaurantanalyzer.model.RestaurantAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RestaurantAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(RestaurantAnalysisService.class);

    @Autowired
    private GoogleMapsUrlParser urlParser;

    @Autowired
    private GooglePlacesClient placesClient;

    @Autowired
    private HalalAnalyzer halalAnalyzer;

    @Autowired
    private ChefEvaluationService chefEvaluationService;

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

    private RestaurantAnalysisResult createErrorResult(String message) {
        RestaurantAnalysisResult result = new RestaurantAnalysisResult();
        result.setSuccess(false);
        result.setMessage(message);
        return result;
    }
}
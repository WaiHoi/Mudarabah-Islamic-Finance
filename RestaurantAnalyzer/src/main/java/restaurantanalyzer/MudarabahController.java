package restaurantanalyzer;

import restaurantanalyzer.model.RestaurantAnalysisResult;
import restaurantanalyzer.service.RestaurantAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for restaurant analysis operations.
 * Provides endpoints for analyzing restaurants from Google Maps URLs
 * and returning comprehensive analysis results including halal status and chef evaluation.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@RestController
@RequestMapping("/restaurantAnalyzer")
@CrossOrigin(origins = "*")
public class MudarabahController {

    /**
     * Service for performing restaurant analysis operations.
     */
    @Autowired
    private RestaurantAnalysisService restaurantAnalysisService;

    /**
     * Analyzes a restaurant from a Google Maps URL.
     * Performs comprehensive analysis including place details extraction,
     * halal status evaluation, and chef complexity assessment.
     *
     * @param request The analysis request containing the Google Maps URL
     * @return ResponseEntity containing the analysis result or error information
     */
    @PostMapping("/analyze")
    public ResponseEntity<RestaurantAnalysisResult> analyzeRestaurant(@RequestBody RestaurantAnalysisRequest request) {
        try {
            System.out.println("🔍 Received restaurant analysis request");

            String googleMapsUrl = request.getGoogleMapsLink();
            if (googleMapsUrl == null || googleMapsUrl.trim().isEmpty()) {
                RestaurantAnalysisResult errorResult = new RestaurantAnalysisResult();
                errorResult.setSuccess(false);
                errorResult.setMessage("Google Maps URL is required");
                return ResponseEntity.badRequest().body(errorResult);
            }

            System.out.println("📋 Processing URL: " + googleMapsUrl);

            RestaurantAnalysisResult result = restaurantAnalysisService.analyzeRestaurant(googleMapsUrl);

            if (result.isSuccess()) {
                System.out.println("✅ Analysis completed successfully");
                return ResponseEntity.ok(result);
            } else {
                System.err.println("❌ Analysis failed: " + result.getMessage());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
            }

        } catch (Exception e) {
            System.err.println("❌ Controller error: " + e.getMessage());
            e.printStackTrace();

            RestaurantAnalysisResult errorResult = new RestaurantAnalysisResult();
            errorResult.setSuccess(false);
            errorResult.setMessage("Internal server error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }

    /**
     * Health check endpoint to verify API availability.
     *
     * @return ResponseEntity with success message if the API is running
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Restaurant Analyzer API is running");
    }
}
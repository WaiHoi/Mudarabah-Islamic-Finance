package net.lab.controller;

import net.lab.dto.RestaurantAnalysisRequest;
import net.lab.model.RestaurantAnalysisResult;
import net.lab.service.RestaurantAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/restaurantAnalyzer")
@CrossOrigin(origins = "*")
public class MudarabahController {

    @Autowired
    private RestaurantAnalysisService restaurantAnalysisService;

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

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Restaurant Analyzer API is running");
    }
}
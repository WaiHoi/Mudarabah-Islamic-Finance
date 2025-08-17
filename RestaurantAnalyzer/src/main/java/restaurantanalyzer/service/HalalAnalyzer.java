package restaurantanalyzer.service;

import restaurantanalyzer.model.HalalCuisineInfo;
import restaurantanalyzer.model.PlaceDetails;
import restaurantanalyzer.model.Review;
import restaurantanalyzer.util.TextAnalysisUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Service for analyzing the halal status and cuisine type of restaurants
@Service
public class HalalAnalyzer {

    // Logger for halal analysis operations
    private static final Logger logger = LoggerFactory.getLogger(HalalAnalyzer.class);

    // Client for making AI analysis requests
    private final GeminiAiClient geminiClient;

    // Constructor that initializes the analyzer with AI client dependency
    public HalalAnalyzer(GeminiAiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    // Analyzes the halal status of a restaurant using comprehensive data analysis
    public HalalCuisineInfo analyzeHalalStatus(PlaceDetails placeDetails) {
        String analysisText = buildAnalysisText(placeDetails);

        if (analysisText.trim().isEmpty()) {
            return createUnknownHalalInfo("No information available for analysis");
        }

        try {
            String analysisResponse = geminiClient.analyzeHalalStatus(placeDetails.getName(), analysisText);
            if (analysisResponse != null && !analysisResponse.trim().isEmpty()) {
                return parseAiAnalysis(analysisResponse);
            }
        } catch (Exception e) {
            logger.error("AI halal analysis failed: {}", e.getMessage());
        }

        // Fallback: basic name-based analysis only
        return performBasicNameAnalysis(placeDetails.getName());
    }

    // Builds a comprehensive text for AI analysis from restaurant data
    private String buildAnalysisText(PlaceDetails placeDetails) {
        StringBuilder text = new StringBuilder();

        if (placeDetails.getName() != null) {
            text.append("Restaurant Name: ").append(placeDetails.getName()).append("\n");
        }

        if (placeDetails.getEditorialSummary() != null) {
            text.append("Editorial Summary: ").append(placeDetails.getEditorialSummary()).append("\n");
        }

        if (placeDetails.getReviews() != null && !placeDetails.getReviews().isEmpty()) {
            text.append("Customer Reviews:\n");
            for (Review review : placeDetails.getReviews()) {
                if (review.getText() != null && !review.getText().trim().isEmpty()) {
                    text.append("- ").append(review.getText()).append("\n");
                }
            }
        }

        return text.toString();
    }

    // Parses the AI analysis response into a structured HalalCuisineInfo object
    private HalalCuisineInfo parseAiAnalysis(String response) {
        String cuisine = TextAnalysisUtils.extractField(response, "CUISINE", "Unknown");
        boolean isHalal = "YES".equalsIgnoreCase(TextAnalysisUtils.extractField(response, "HALAL", "NO"));
        boolean servesPork = "YES".equalsIgnoreCase(TextAnalysisUtils.extractField(response, "PORK", "NO"));
        String confidence = TextAnalysisUtils.extractField(response, "CONFIDENCE", "LOW");
        String evidence = TextAnalysisUtils.extractField(response, "EVIDENCE", "");
        String explanation = TextAnalysisUtils.extractField(response, "EXPLANATION", "Analysis completed");

        StringBuilder fullExplanation = new StringBuilder();
        fullExplanation.append("AI Analysis (Confidence: ").append(confidence).append("): ");
        fullExplanation.append(explanation);
        if (!evidence.isEmpty()) {
            fullExplanation.append(" Evidence: ").append(evidence);
        }

        return new HalalCuisineInfo(isHalal, servesPork, cuisine, fullExplanation.toString(), confidence);
    }

    // Performs basic halal analysis based solely on restaurant name
    private HalalCuisineInfo performBasicNameAnalysis(String restaurantName) {
        if (restaurantName == null) {
            return createUnknownHalalInfo("No restaurant name available");
        }

        String lowerName = restaurantName.toLowerCase();

        // Check for obvious halal indicators in name
        if (lowerName.contains("halal") || lowerName.contains("muslim") ||
                lowerName.contains("islamic") || lowerName.contains("syariah")) {
            return new HalalCuisineInfo(true, false, "Unknown",
                    "Restaurant name indicates halal status", "MEDIUM");
        }

        // Check for obvious non-halal indicators
        if (lowerName.contains("pork") || lowerName.contains("pig") ||
                lowerName.contains("bacon") || lowerName.contains("ham")) {
            return new HalalCuisineInfo(false, true, "Unknown",
                    "Restaurant name suggests pork dishes are served", "HIGH");
        }

        return createUnknownHalalInfo("No clear halal indicators found in restaurant name");
    }

    // Creates a default HalalCuisineInfo object for unknown status
    private HalalCuisineInfo createUnknownHalalInfo(String reason) {
        return new HalalCuisineInfo(false, false, "Unknown",
                reason + ". Recommend verifying directly with the restaurant.", "LOW");
    }
}
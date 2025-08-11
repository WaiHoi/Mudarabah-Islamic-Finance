package restaurantanalyzer.service;

import restaurantanalyzer.model.ChefEvaluationInfo;
import restaurantanalyzer.model.PlaceDetails;
import restaurantanalyzer.model.Review;
import restaurantanalyzer.util.TextAnalysisUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for evaluating the complexity of chef skills and culinary requirements
 * at a restaurant. Analyzes reviews, editorial summaries, and price levels to
 * determine the skill level required for chefs working at the establishment.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@Service
public class ChefEvaluationService {

    /**
     * Logger for chef evaluation operations.
     */
    private static final Logger logger = LoggerFactory.getLogger(ChefEvaluationService.class);

    /**
     * Client for making AI analysis requests.
     */
    private final GeminiAiClient geminiClient;

    /**
     * Constructor that initializes the service with AI client dependency.
     *
     * @param geminiClient The Gemini AI client for performing analysis
     */
    public ChefEvaluationService(GeminiAiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    /**
     * Evaluates the complexity of chef skills required at a restaurant.
     * Uses AI analysis of reviews and restaurant data to determine skill requirements,
     * cooking techniques, and chef experience level needed.
     *
     * @param placeDetails Complete restaurant information including reviews and details
     * @return ChefEvaluationInfo containing complexity analysis and skill requirements
     */
    public ChefEvaluationInfo evaluateChefComplexity(PlaceDetails placeDetails) {
        String reviewText = collectReviewText(placeDetails);

        try {
            String analysisResponse = geminiClient.analyzeChefComplexity(
                    placeDetails.getName(),
                    reviewText,
                    placeDetails.getEditorialSummary(),
                    placeDetails.getPriceLevel()
            );

            if (analysisResponse != null && !analysisResponse.trim().isEmpty()) {
                return parseAiAnalysis(analysisResponse);
            }
        } catch (Exception e) {
            logger.error("AI chef complexity analysis failed: {}", e.getMessage());
        }

        // Simple fallback based on price level only
        return createBasicEvaluation(placeDetails.getPriceLevel());
    }

    /**
     * Collects and concatenates all review text from the place details.
     *
     * @param placeDetails The restaurant details containing reviews
     * @return Concatenated review text, or empty string if no reviews available
     */
    private String collectReviewText(PlaceDetails placeDetails) {
        if (placeDetails.getReviews() == null || placeDetails.getReviews().isEmpty()) {
            return "";
        }

        StringBuilder text = new StringBuilder();
        for (Review review : placeDetails.getReviews()) {
            if (review.getText() != null && !review.getText().trim().isEmpty()) {
                text.append(review.getText()).append(" ");
            }
        }
        return text.toString().trim();
    }

    /**
     * Parses the AI analysis response into a structured ChefEvaluationInfo object.
     * Extracts complexity scores, required skills, cooking techniques, and other
     * evaluation metrics from the formatted AI response.
     *
     * @param response The formatted response from the AI analysis
     * @return ChefEvaluationInfo containing parsed evaluation data
     */
    private ChefEvaluationInfo parseAiAnalysis(String response) {
        String overallComplexity = TextAnalysisUtils.extractField(response, "COMPLEXITY", "Medium");
        double complexityScore = parseComplexityScore(TextAnalysisUtils.extractField(response, "SCORE", "5.0"));
        String chefLevel = TextAnalysisUtils.extractField(response, "CHEF_LEVEL", "Intermediate");
        String confidence = TextAnalysisUtils.extractField(response, "CONFIDENCE", "Medium");
        String evaluationSummary = TextAnalysisUtils.extractField(response, "SUMMARY", "Analysis completed");

        List<String> skillsRequired = parseListField(response, "SKILLS");
        List<String> complexDishes = parseListField(response, "COMPLEX_DISHES");
        List<String> cookingTechniques = parseListField(response, "TECHNIQUES");
        String kitchenDemands = TextAnalysisUtils.extractField(response, "KITCHEN_DEMANDS", "Standard kitchen requirements");

        ChefEvaluationInfo evaluation = new ChefEvaluationInfo(overallComplexity, complexityScore, chefLevel, evaluationSummary);
        evaluation.setSkillsRequired(skillsRequired);
        evaluation.setComplexDishes(complexDishes);
        evaluation.setCookingTechniques(cookingTechniques);
        evaluation.setKitchenDemands(kitchenDemands);
        evaluation.setConfidence(confidence);

        return evaluation;
    }

    /**
     * Parses a complexity score from text, handling various formats.
     *
     * @param scoreText The score text to parse (may contain non-numeric characters)
     * @return The parsed score as a double, or 5.0 as default for medium complexity
     */
    private double parseComplexityScore(String scoreText) {
        try {
            return Double.parseDouble(scoreText.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 5.0; // default medium complexity
        }
    }

    /**
     * Parses a comma-separated list field from the AI response.
     *
     * @param response The full AI response text
     * @param fieldName The name of the field containing the list
     * @return List of parsed string values, empty list if field not found
     */
    private List<String> parseListField(String response, String fieldName) {
        String listText = TextAnalysisUtils.extractField(response, fieldName, "");
        if (listText.isEmpty()) {
            return new ArrayList<>();
        }

        return Arrays.stream(listText.split("[,;|]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Creates a basic evaluation based solely on restaurant price level.
     * Used as a fallback when AI analysis is unavailable.
     *
     * @param priceLevel The restaurant's price level (0-4)
     * @return ChefEvaluationInfo with basic evaluation based on price level
     */
    private ChefEvaluationInfo createBasicEvaluation(int priceLevel) {
        String complexity;
        double score;
        String chefLevel;
        String summary;

        switch (priceLevel) {
            case 0:
            case 1:
                complexity = "Low";
                score = 3.0;
                chefLevel = "Entry Level / Line Cook";
                summary = "Basic cooking skills required for simple, fast-casual preparation";
                break;
            case 2:
                complexity = "Medium";
                score = 5.0;
                chefLevel = "Junior Chef / Commis Chef";
                summary = "Standard cooking skills with some specialty techniques";
                break;
            case 3:
                complexity = "High";
                score = 7.0;
                chefLevel = "Sous Chef / Senior Cook";
                summary = "Advanced cooking skills with complex dish preparation";
                break;
            case 4:
                complexity = "Very High";
                score = 9.0;
                chefLevel = "Head Chef / Executive Chef";
                summary = "Expert-level culinary skills for fine dining establishment";
                break;
            default:
                complexity = "Medium";
                score = 5.0;
                chefLevel = "Intermediate Chef";
                summary = "Standard professional cooking skills required";
                break;
        }

        ChefEvaluationInfo evaluation = new ChefEvaluationInfo(complexity, score, chefLevel, summary);
        evaluation.setConfidence("LOW");
        evaluation.setKitchenDemands("Standard professional kitchen setup");
        evaluation.setSkillsRequired(List.of("Basic culinary skills", "Food safety knowledge"));
        evaluation.setCookingTechniques(new ArrayList<>());
        evaluation.setComplexDishes(new ArrayList<>());

        return evaluation;
    }
}
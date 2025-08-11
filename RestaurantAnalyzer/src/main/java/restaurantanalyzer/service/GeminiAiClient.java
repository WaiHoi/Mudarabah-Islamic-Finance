package restaurantanalyzer.service;

import restaurantanalyzer.ApiConfig;
import restaurantanalyzer.util.HttpUtils;
import restaurantanalyzer.util.JsonUtils;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Client service for interacting with Google's Gemini AI API.
 * Provides methods for analyzing restaurant halal status and chef complexity
 * using natural language processing capabilities.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@Service
public class GeminiAiClient {

    /**
     * Configuration containing API keys and endpoints.
     */
    private final ApiConfig config;

    /**
     * Constructor that initializes the client with API configuration.
     *
     * @param config The API configuration containing keys and endpoints
     */
    public GeminiAiClient(ApiConfig config) {
        this.config = config;
    }

    /**
     * Makes a generic call to the Gemini AI API with the provided prompt.
     *
     * @param prompt The text prompt to send to the AI
     * @return The AI's response text, or error message if call fails
     */
    public String callGeminiApi(String prompt) {
        if (!config.hasValidGeminiApiKey()) {
            return "Missing or Invalid Gemini API Key";
        }

        try {
            URL url = new URL(ApiConfig.GEMINI_API_URL + config.getGeminiApiKey());
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);

            String jsonInput = String.format(
                    "{\"contents\":[{\"parts\":[{\"text\":\"%s\"}]}]}",
                    JsonUtils.escapeJson(prompt));

            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = jsonInput.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = connection.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                String response = HttpUtils.readResponse(connection.getInputStream());
                return JsonUtils.extractTextFromGeminiResponse(response);
            } else {
                String errorResponse = HttpUtils.readResponse(connection.getErrorStream());
                System.err.println("Gemini API call failed: " + errorResponse);
                return null;
            }
        } catch (Exception e) {
            System.err.println("Error calling Gemini API: " + e.getMessage());
            return null;
        }
    }

    /**
     * Analyzes the halal status of a restaurant using AI.
     *
     * @param restaurantName Name of the restaurant
     * @param reviewText Customer reviews and restaurant information
     * @return Structured analysis response from the AI
     */
    public String analyzeHalalStatus(String restaurantName, String reviewText) {
        String prompt = buildHalalAnalysisPrompt(restaurantName, reviewText);
        return callGeminiApi(prompt);
    }

    /**
     * Builds a comprehensive prompt for halal status analysis.
     *
     * @param restaurantName Name of the restaurant
     * @param reviewText Customer reviews and information
     * @return Formatted prompt for AI analysis
     */
    private String buildHalalAnalysisPrompt(String restaurantName, String reviewText) {
        return "Analyze the following restaurant reviews and information to determine halal status. " +
                "Restaurant name: '" + restaurantName + "'\n\n" +
                "Customer reviews and information:\n" + reviewText + "\n\n" +
                "Please provide a detailed analysis in this EXACT format:\n" +
                "CUISINE: [type of cuisine based on name and reviews]\n" +
                "HALAL: [YES/NO/UNKNOWN]\n" +
                "PORK: [YES/NO/UNKNOWN] (whether they serve pork dishes)\n" +
                "CONFIDENCE: [HIGH/MEDIUM/LOW] (how confident you are in this assessment)\n" +
                "EVIDENCE: [specific quotes or evidence from reviews that support your conclusion]\n" +
                "EXPLANATION: [detailed reasoning for your decision]\n\n" +
                "Guidelines for analysis:\n" +
                "- Look for explicit mentions of halal certification, halal status, or Muslim-friendly\n" +
                "- Consider mentions of pork, bacon, ham, or other non-halal ingredients\n" +
                "- Pay attention to context - someone saying 'no pork options' might indicate halal-friendly\n" +
                "- Consider indirect indicators like 'Muslim-friendly', 'suitable for Muslims', etc.\n" +
                "- Be aware of sarcasm or negative contexts\n" +
                "- If reviews mention both halal and non-halal items, explain the contradiction\n" +
                "- Default to UNKNOWN if there's insufficient evidence\n" +
                "- Consider the restaurant name and cuisine type as additional context";
    }

    /**
     * Analyzes the complexity of chef skills required at a restaurant.
     *
     * @param restaurantName Name of the restaurant
     * @param reviewText Customer reviews and restaurant information
     * @param editorialSummary Editorial description from Google Places
     * @param priceLevel Price level of the restaurant (0-4)
     * @return Structured analysis response about chef complexity
     */
    public String analyzeChefComplexity(String restaurantName, String reviewText, String editorialSummary, int priceLevel) {
        String prompt = buildChefComplexityPrompt(restaurantName, reviewText, editorialSummary, priceLevel);
        return callGeminiApi(prompt);
    }

    /**
     * Builds a comprehensive prompt for chef complexity analysis.
     *
     * @param restaurantName Name of the restaurant
     * @param reviewText Customer reviews and information
     * @param editorialSummary Editorial description
     * @param priceLevel Price level (0-4)
     * @return Formatted prompt for AI analysis
     */
    private String buildChefComplexityPrompt(String restaurantName, String reviewText, String editorialSummary, int priceLevel) {
        String priceLevelText;
        switch (priceLevel) {
            case 0:
            case 1: priceLevelText = "Inexpensive"; break;
            case 2: priceLevelText = "Moderate"; break;
            case 3: priceLevelText = "Expensive"; break;
            case 4: priceLevelText = "Very Expensive"; break;
            default: priceLevelText = "Unknown"; break;
        }

        return "As a culinary expert, analyze the following restaurant information to evaluate the complexity of dishes and skills required for a chef who worked at this establishment. " +
                "This analysis is for evaluating a chef's professional experience and capabilities.\n\n" +

                "Restaurant: '" + restaurantName + "'\n" +
                "Price Level: " + priceLevelText + " (Level " + priceLevel + "/4)\n" +
                (editorialSummary != null ? "Editorial Summary: " + editorialSummary + "\n" : "") +
                "Customer Reviews:\n" + reviewText + "\n\n" +

                "Please provide a detailed chef evaluation analysis in this EXACT format:\n" +
                "COMPLEXITY: [Low/Medium/High/Very High] (overall dish complexity)\n" +
                "SCORE: [1.0-10.0] (numerical complexity score)\n" +
                "CHEF_LEVEL: [Entry Level/Junior Chef/Sous Chef/Head Chef/Master Chef] (required experience level)\n" +
                "CONFIDENCE: [HIGH/MEDIUM/LOW] (confidence in this assessment)\n" +
                "SKILLS: [comma-separated list of key culinary skills required]\n" +
                "COMPLEX_DISHES: [comma-separated list of complex dishes mentioned in reviews]\n" +
                "TECHNIQUES: [comma-separated list of cooking techniques identified]\n" +
                "KITCHEN_DEMANDS: [description of kitchen equipment and setup requirements]\n" +
                "SUMMARY: [detailed evaluation of what working here would demonstrate about chef's capabilities]\n\n" +

                "Analysis Guidelines:\n" +
                "- Consider dish complexity based on ingredients, preparation methods, and presentation\n" +
                "- Evaluate cooking techniques mentioned (grilling, braising, sous vide, molecular gastronomy, etc.)\n" +
                "- Assess service style (fast casual, fine dining, etc.) and its impact on skills\n" +
                "- Look for mentions of specific dishes, cooking methods, and culinary terminology\n" +
                "- Consider price level as indicator of complexity and quality expectations\n" +
                "- Factor in cuisine type (molecular gastronomy = very high, fast food = low)\n" +
                "- Identify management and leadership skills if applicable\n" +
                "- Consider volume and pace of service mentioned in reviews\n" +
                "- Look for mentions of creativity, innovation, and special dietary accommodations\n" +
                "- Assess knife skills, sauce work, temperature control, and presentation standards";
    }
}
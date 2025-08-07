/**
 * GeminiService.java
 */
package ingredientspermeal;

import ingredientspermeal.dto.GeminiRequest;
import ingredientspermeal.dto.GeminiResponse;
import ingredientspermeal.dto.IngredientResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for interacting with Google Gemini AI API to extract ingredients and quantities.
 *
 * <p>This service provides functionality to query the Gemini AI API for ingredient lists
 * and quantities for specific dishes. It handles response parsing in multiple formats
 * including JSON and regex-based extraction as fallback mechanisms.</p>
 *
 * <p>The service uses reactive programming with Spring WebFlux for non-blocking
 * HTTP operations and returns results wrapped in Mono for asynchronous processing.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    /**
     * Regex pattern to extract ingredient information in structured JSON-like format.
     * Matches: "ingredientName": "name", "ingredientGrams": number
     */
    private static final Pattern INGREDIENT_PATTERN = Pattern.compile(
            "\"ingredientName\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"ingredientGrams\"\\s*:\\s*(\\d+(?:\\.\\d+)?)"
    );

    /**
     * Fallback regex pattern for simple ingredient format.
     * Matches: ingredient_name: number g
     */
    private static final Pattern SIMPLE_PATTERN = Pattern.compile(
            "([^:]+):\\s*(\\d+(?:\\.\\d+)?)\\s*g"
    );

    /**
     * Template for Indonesian language prompt to request ingredient information.
     * Expects dish name as format parameter and instructs AI to return JSON format.
     */
    private static final String INGREDIENTS_PROMPT_TEMPLATE =
            "Berikan daftar bahan-bahan untuk membuat %s untuk 1 porsi. " +
                    "Format respons harus berupa JSON array dengan struktur berikut:\n" +
                    "[\n" +
                    "  {\"ingredientName\": \"nama_bahan\", \"ingredientGrams\": jumlah_gram},\n" +
                    "  {\"ingredientName\": \"nama_bahan\", \"ingredientGrams\": jumlah_gram}\n" +
                    "]\n\n" +
                    "Contoh untuk nasi goreng:\n" +
                    "[\n" +
                    "  {\"ingredientName\": \"beras\", \"ingredientGrams\": 100},\n" +
                    "  {\"ingredientName\": \"telur\", \"ingredientGrams\": 50},\n" +
                    "  {\"ingredientName\": \"bawang putih\", \"ingredientGrams\": 5}\n" +
                    "]\n\n" +
                    "PENTING:\n" +
                    "- Berikan HANYA JSON array, tidak ada teks tambahan\n" +
                    "- Gunakan nama bahan dalam bahasa Indonesia\n" +
                    "- Semua jumlah dalam gram untuk 1 porsi\n" +
                    "- Jangan sertakan bumbu optional atau secukupnya";

    /**
     * Google Gemini API key injected from application properties.
     */
    @Value("${gemini.api.key}")
    private String geminiApiKey;

    /**
     * Google Gemini API base URL injected from application properties.
     */
    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    /**
     * WebClient instance for making HTTP requests to external APIs.
     */
    private final WebClient webClient;

    /**
     * Jackson ObjectMapper for JSON parsing and serialization.
     */
    private final ObjectMapper objectMapper;

    /**
     * Constructs a new GeminiService with the required dependencies.
     *
     * @param webClientBuilder WebClient builder for creating HTTP clients
     * @param objectMapper Jackson ObjectMapper for JSON operations
     */
    public GeminiService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    /**
     * Retrieves ingredients with their quantities in grams for a given dish.
     *
     * <p>This method sends a request to the Gemini AI API asking for ingredients
     * and quantities for the specified dish. The response is parsed and returned
     * as a list of IngredientResponse objects.</p>
     *
     * @param dishName the name of the dish to get ingredients for (must not be null or empty)
     * @return Mono containing list of ingredients with quantities, empty list if no ingredients found
     * @throws IllegalArgumentException if dishName is null or empty
     */
    public Mono<List<IngredientResponse>> getIngredientsWithQuantities(String dishName) {
        String prompt = String.format(INGREDIENTS_PROMPT_TEMPLATE, dishName);

        logger.info("Requesting ingredients with quantities for: {}", dishName);

        return sendGeminiRequest(prompt)
                .map(response -> extractIngredientsFromResponse(response, dishName))
                .onErrorResume(error -> handleError(error, dishName));
    }

    /**
     * Sends an HTTP POST request to the Gemini API with the specified prompt.
     *
     * @param prompt the text prompt to send to the AI API
     * @return Mono containing the GeminiResponse from the API
     * @throws RuntimeException if the API returns an error status code
     */
    private Mono<GeminiResponse> sendGeminiRequest(String prompt) {
        GeminiRequest request = createGeminiRequest(prompt);
        String fullUrl = geminiApiUrl + geminiApiKey;

        return webClient.post()
                .uri(fullUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        clientResponse -> clientResponse.bodyToMono(String.class)
                                .flatMap(errorBody -> Mono.error(new RuntimeException(
                                        String.format("Gemini API error: %s - %s", clientResponse.statusCode(), errorBody)))))
                .bodyToMono(GeminiResponse.class);
    }

    /**
     * Creates a GeminiRequest object from a text prompt.
     *
     * @param prompt the text prompt to include in the request
     * @return GeminiRequest object ready to be sent to the API
     */
    private GeminiRequest createGeminiRequest(String prompt) {
        GeminiRequest.Part part = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(Collections.singletonList(part));
        return new GeminiRequest(Collections.singletonList(content));
    }

    /**
     * Extracts ingredient information from the Gemini API response.
     *
     * <p>This method attempts multiple parsing strategies:
     * 1. JSON parsing (preferred)
     * 2. Regex pattern matching (fallback)
     * 3. Simple regex pattern (final fallback)</p>
     *
     * @param response the GeminiResponse object from the API
     * @param dishName the dish name for logging purposes
     * @return List of IngredientResponse objects, empty if parsing fails
     */
    private List<IngredientResponse> extractIngredientsFromResponse(GeminiResponse response, String dishName) {
        String responseText = extractResponseText(response);

        if (responseText == null || responseText.trim().isEmpty()) {
            logger.warn("Empty response from Gemini for dish: {}", dishName);
            return Collections.emptyList();
        }

        logger.debug("Raw Gemini response: {}", responseText);

        // Try to parse as JSON first
        List<IngredientResponse> ingredients = parseJsonResponse(responseText);

        if (!ingredients.isEmpty()) {
            logger.info("Successfully parsed {} ingredients from JSON for {}", ingredients.size(), dishName);
            return ingredients;
        }

        // Fallback to regex parsing
        ingredients = parseWithRegex(responseText);

        if (!ingredients.isEmpty()) {
            logger.info("Successfully parsed {} ingredients with regex for {}", ingredients.size(), dishName);
            return ingredients;
        }

        logger.warn("Could not parse any ingredients from response for dish: {}", dishName);
        return Collections.emptyList();
    }

    /**
     * Attempts to parse the response text as a JSON array of ingredients.
     *
     * @param responseText the raw response text from the API
     * @return List of IngredientResponse objects if JSON parsing succeeds, empty list otherwise
     */
    private List<IngredientResponse> parseJsonResponse(String responseText) {
        try {
            // Clean the response text to extract JSON
            String cleanedResponse = extractJsonFromText(responseText);

            JsonNode jsonArray = objectMapper.readTree(cleanedResponse);

            if (jsonArray.isArray()) {
                List<IngredientResponse> ingredients = new ArrayList<>();

                for (JsonNode item : jsonArray) {
                    if (item.has("ingredientName") && item.has("ingredientGrams")) {
                        String name = item.get("ingredientName").asText();
                        int grams = item.get("ingredientGrams").asInt();

                        if (!name.trim().isEmpty() && grams > 0) {
                            ingredients.add(new IngredientResponse(name.trim(), grams));
                        }
                    }
                }

                return ingredients;
            }
        } catch (Exception e) {
            logger.debug("Failed to parse as JSON: {}", e.getMessage());
        }

        return Collections.emptyList();
    }

    /**
     * Extracts JSON array from mixed text response by finding array brackets.
     *
     * @param text the response text that may contain JSON embedded in other text
     * @return the extracted JSON string, or original text if no JSON array found
     */
    private String extractJsonFromText(String text) {
        // Find JSON array in the text
        int startIndex = text.indexOf('[');
        int endIndex = text.lastIndexOf(']');

        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            return text.substring(startIndex, endIndex + 1);
        }

        return text;
    }

    /**
     * Parses ingredients using regex patterns as a fallback when JSON parsing fails.
     *
     * <p>This method tries two different regex patterns:
     * 1. Structured pattern for JSON-like text
     * 2. Simple pattern for "name: quantity g" format</p>
     *
     * @param responseText the raw response text to parse
     * @return List of IngredientResponse objects extracted via regex
     */
    private List<IngredientResponse> parseWithRegex(String responseText) {
        List<IngredientResponse> ingredients = new ArrayList<>();

        // Try structured pattern first
        Matcher matcher = INGREDIENT_PATTERN.matcher(responseText);
        while (matcher.find()) {
            String name = matcher.group(1).trim();
            int grams = (int) Math.round(Double.parseDouble(matcher.group(2)));
            ingredients.add(new IngredientResponse(name, grams));
        }

        if (!ingredients.isEmpty()) {
            return ingredients;
        }

        // Try simple pattern
        matcher = SIMPLE_PATTERN.matcher(responseText);
        while (matcher.find()) {
            String name = matcher.group(1).trim();
            int grams = (int) Math.round(Double.parseDouble(matcher.group(2)));
            ingredients.add(new IngredientResponse(name, grams));
        }

        return ingredients;
    }

    /**
     * Extracts the text content from a GeminiResponse object.
     *
     * @param response the GeminiResponse object to extract text from
     * @return the text content, or empty string if not found
     */
    private String extractResponseText(GeminiResponse response) {
        return Optional.ofNullable(response)
                .map(GeminiResponse::getCandidates)
                .filter(candidates -> !candidates.isEmpty())
                .map(candidates -> candidates.get(0))
                .map(GeminiResponse.Candidate::getContent)
                .map(GeminiResponse.Content::getParts)
                .filter(parts -> !parts.isEmpty())
                .map(parts -> parts.get(0))
                .map(GeminiResponse.Part::getText)
                .orElse("");
    }

    /**
     * Handles errors that occur during ingredient processing.
     *
     * @param error the error that occurred
     * @param dishName the dish name for logging purposes
     * @return Mono containing an empty list as fallback result
     */
    private Mono<List<IngredientResponse>> handleError(Throwable error, String dishName) {
        logger.error("Error getting ingredients for {}: {}", dishName, error.getMessage());
        return Mono.just(Collections.emptyList());
    }
}
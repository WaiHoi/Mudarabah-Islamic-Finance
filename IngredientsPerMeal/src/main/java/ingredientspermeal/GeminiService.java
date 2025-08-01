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
 */
@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    // Pattern to extract ingredient information from Gemini response
    private static final Pattern INGREDIENT_PATTERN = Pattern.compile(
            "\"ingredientName\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"ingredientGrams\"\\s*:\\s*(\\d+(?:\\.\\d+)?)"
    );

    // Alternative patterns for different response formats
    private static final Pattern SIMPLE_PATTERN = Pattern.compile(
            "([^:]+):\\s*(\\d+(?:\\.\\d+)?)\\s*g"
    );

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

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public GeminiService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    /**
     * Get ingredients with their quantities in grams for a given dish.
     *
     * @param dishName the name of the dish
     * @return Mono containing list of ingredients with quantities
     */
    public Mono<List<IngredientResponse>> getIngredientsWithQuantities(String dishName) {
        String prompt = String.format(INGREDIENTS_PROMPT_TEMPLATE, dishName);

        logger.info("Requesting ingredients with quantities for: {}", dishName);

        return sendGeminiRequest(prompt)
                .map(response -> extractIngredientsFromResponse(response, dishName))
                .onErrorResume(error -> handleError(error, dishName));
    }

    /**
     * Send request to Gemini API.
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
     * Create Gemini request object.
     */
    private GeminiRequest createGeminiRequest(String prompt) {
        GeminiRequest.Part part = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(Collections.singletonList(part));
        return new GeminiRequest(Collections.singletonList(content));
    }

    /**
     * Extract ingredients from Gemini response.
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
     * Try to parse response as JSON.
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
     * Extract JSON from mixed text response.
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
     * Parse ingredients using regex patterns.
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
     * Extract response text from Gemini API response.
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
     * Handle errors during processing.
     */
    private Mono<List<IngredientResponse>> handleError(Throwable error, String dishName) {
        logger.error("Error getting ingredients for {}: {}", dishName, error.getMessage());
        return Mono.just(Collections.emptyList());
    }
}
package net.lab.service;

import net.lab.gemini.GeminiRequest;
import net.lab.gemini.GeminiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for interacting with Google Gemini AI API.
 * Handles ingredient extraction and price calculation requests.
 */
@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    // Regex patterns for price extraction
    private static final Pattern[] PRICE_PATTERNS = {
            Pattern.compile("TOTAL:\\s*Rp\\s*([\\d,\\.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Rp\\s*([\\d,\\.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("([\\d,\\.]+)\\s*rupiah", Pattern.CASE_INSENSITIVE),
            Pattern.compile("total.*?([\\d,\\.]+)", Pattern.CASE_INSENSITIVE)
    };

    // Updated prompt templates with Bahasa Indonesia requirements
    private static final String INGREDIENTS_PROMPT_TEMPLATE =
            "Daftar bahan-bahan untuk membuat %s. " +
                    "Jawab HANYA dalam Bahasa Indonesia. " +
                    "Format: buat daftar bernomor, setiap bahan diberi nomor dan baris baru. " +
                    "JANGAN berikan terjemahan bahasa Inggris dalam kurung seperti '(dry potato)'. " +
                    "JANGAN sertakan takaran seperti '1 sendok makan' atau '1 cangkir'. " +
                    "Contoh format:\\n" +
                    "1. beras\\n" +
                    "2. daging sapi\\n" +
                    "3. bawang merah\\n" +
                    "Berikan hanya daftar bernomor, tanpa penjelasan tambahan.";

    private static final String PRICE_CALCULATION_PROMPT_TEMPLATE =
            "Hitung biaya untuk membuat SATU porsi %s.\n\n" +
                    "DATA BAHAN:\n%s\n" +
                    "INSTRUKSI:\n" +
                    "1. Perkirakan jumlah yang realistis untuk SATU porsi\n" +
                    "2. Hitung biaya menggunakan harga per gram jika tersedia\n" +
                    "3. Berikan HANYA:\n" +
                    "   - Total harga akhir dalam format: 'TOTAL: Rp XXXX'\n" +
                    "   - Catatan akurasi singkat (1-2 kalimat)\n" +
                    "4. Jawab dalam Bahasa Indonesia\n" +
                    "5. Maksimal 100 kata\n" +
                    "6. Tidak perlu rincian detail, hanya harga akhir dan penilaian akurasi";

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.price.calc.api.url:}")
    private String geminiPriceCalcApiUrl;

    private final WebClient webClient;

    public GeminiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Extract ingredients list for a given food name.
     *
     * @param foodName the name of the food/dish
     * @return Mono containing the ingredients list as a string
     */
    public Mono<String> getIngredients(String foodName) {
        String prompt = String.format(INGREDIENTS_PROMPT_TEMPLATE, foodName);

        logger.debug("Requesting ingredients for: {}", foodName);

        return sendGeminiRequest(prompt, geminiApiUrl)
                .map(response -> extractResponseText(response, "ingredients for " + foodName))
                .map(this::cleanIngredientsResponse)
                .onErrorResume(error -> handleIngredientsError(error, foodName));
    }

    /**
     * Extract ingredients list for a given food name and return as List.
     * This method provides better separation of ingredients.
     *
     * @param foodName the name of the food/dish
     * @return Mono containing the ingredients as a List of strings
     */
    public Mono<List<String>> getIngredientsAsList(String foodName) {
        return getIngredients(foodName)
                .map(this::splitIngredientsToList);
    }

    /**
     * Calculate dish price with detailed ingredient information.
     *
     * @param foodName the name of the food/dish
     * @param ingredientDetails detailed information about ingredients and their prices
     * @return Mono containing price calculation results
     */
    public Mono<Map<String, Object>> calculateDishPriceWithDetails(String foodName,
                                                                   Map<String, Map<String, Object>> ingredientDetails) {
        if (ingredientDetails.isEmpty()) {
            return Mono.just(createEmptyPriceResult("Tidak ditemukan informasi produk untuk bahan-bahan.",
                    "Tidak dapat menghitung - tidak ada data bahan tersedia."));
        }

        String prompt = buildPriceCalculationPrompt(foodName, ingredientDetails);
        String apiUrl = getPriceCalculationApiUrl();

        logger.debug("Requesting price calculation for: {}", foodName);

        return sendGeminiRequest(prompt, apiUrl)
                .map(response -> processPriceCalculationResponse(response, foodName))
                .onErrorResume(error -> handlePriceCalculationError(error, foodName));
    }

    /**
     * Legacy method for backward compatibility.
     * Calculate dish price with simple ingredient prices.
     */
    @Deprecated
    public Mono<String> calculateDishPrice(String foodName, Map<String, Double> ingredientPrices) {
        if (ingredientPrices.isEmpty()) {
            return Mono.just("Tidak ditemukan harga untuk bahan-bahan dalam menghitung harga " + foodName + ".");
        }

        String prompt = buildLegacyPricePrompt(foodName, ingredientPrices);
        String apiUrl = getPriceCalculationApiUrl();

        return sendGeminiRequest(prompt, apiUrl)
                .map(response -> extractResponseText(response, "price calculation for " + foodName))
                .onErrorResume(error -> handlePriceCalculationError(error, foodName)
                        .map(result -> (String) result.get("calculation")));
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Clean ingredients response to remove English translations and unwanted formatting.
     */
    private String cleanIngredientsResponse(String ingredientsText) {
        if (ingredientsText == null || ingredientsText.trim().isEmpty()) {
            return ingredientsText;
        }

        // Remove English translations in parentheses like "(dry potato)"
        String cleaned = ingredientsText.replaceAll("\\s*\\([^)]*\\)", "");

        // Remove common English words that might appear
        cleaned = cleaned.replaceAll("\\b(dry|fresh|raw|cooked|fried|steamed|boiled)\\b", "");

        // Handle case where numbered list got flattened into single line by calling code
        // Split on number patterns like "2. ", "3. ", etc.
        if (cleaned.contains("2. ") || cleaned.contains("3. ")) {
            // Split on numbered patterns and rebuild with line breaks
            String[] parts = cleaned.split("(?=\\d+\\. )");
            StringBuilder result = new StringBuilder();

            for (String part : parts) {
                if (!part.trim().isEmpty()) {
                    // Remove the number and clean up
                    String cleanPart = part.replaceAll("^\\d+\\.\\s*", "").trim();
                    if (!cleanPart.isEmpty()) {
                        result.append(cleanPart).append("\n");
                    }
                }
            }
            return result.toString().trim();
        }

        // Clean up extra spaces
        cleaned = cleaned.replaceAll("\\s+", " ");

        // Clean up each line (original logic for proper line-separated responses)
        String[] lines = cleaned.split("\n");
        StringBuilder result = new StringBuilder();

        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty()) {
                // Remove bullet points, numbers, and other formatting
                line = line.replaceAll("^[•\\-\\*\\d\\.\\)\\s]+", "").trim();
                if (!line.isEmpty()) {
                    result.append(line).append("\n");
                }
            }
        }

        return result.toString().trim();
    }

    /**
     * Split ingredients text into individual ingredient list.
     * This method helps ensure ingredients are properly separated.
     */
    public List<String> splitIngredientsToList(String ingredientsText) {
        List<String> ingredients = new ArrayList<>();

        if (ingredientsText == null || ingredientsText.trim().isEmpty()) {
            return ingredients;
        }

        // Clean the response first
        String cleaned = cleanIngredientsResponse(ingredientsText);

        // Split by newlines first
        String[] lines = cleaned.split("\n");

        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty()) {
                // Remove bullet points, numbers, and other formatting
                line = line.replaceAll("^[•\\-\\*\\d\\.\\)\\s]+", "").trim();

                // If line still contains multiple ingredients separated by commas or other delimiters
                if (line.contains(",") || line.contains(" dan ") || line.contains(" serta ")) {
                    // Split by common separators
                    String[] parts = line.split("[,]|\\s+dan\\s+|\\s+serta\\s+");
                    for (String part : parts) {
                        part = part.trim();
                        if (!part.isEmpty() && !isGenericTerm(part)) {
                            ingredients.add(part);
                        }
                    }
                } else if (!isGenericTerm(line)) {
                    ingredients.add(line);
                }
            }
        }

        return ingredients;
    }

    /**
     * Check if the term is too generic to be useful for price lookup.
     */
    private boolean isGenericTerm(String term) {
        String lowerTerm = term.toLowerCase();
        return lowerTerm.contains("bumbu lainnya") ||
                lowerTerm.contains("sayuran pelengkap") ||
                lowerTerm.contains("lainnya") ||
                lowerTerm.equals("air") ||
                lowerTerm.length() < 3;
    }

    /**
     * Send a request to the Gemini API.
     */
    private Mono<GeminiResponse> sendGeminiRequest(String prompt, String apiUrl) {
        GeminiRequest request = createGeminiRequest(prompt);
        String fullUrl = apiUrl + geminiApiKey;

        return webClient.post()
                .uri(fullUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        clientResponse -> handleGeminiApiError(clientResponse))
                .bodyToMono(GeminiResponse.class);
    }

    /**
     * Create a Gemini request object from a prompt.
     */
    private GeminiRequest createGeminiRequest(String prompt) {
        GeminiRequest.Part part = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(Collections.singletonList(part));
        return new GeminiRequest(Collections.singletonList(content));
    }

    /**
     * Handle Gemini API errors.
     */
    private Mono<? extends Throwable> handleGeminiApiError(ClientResponse clientResponse) {
        return clientResponse.bodyToMono(String.class)
                .flatMap(errorBody -> Mono.error(new RuntimeException(
                        String.format("Gemini API error: %s - %s", clientResponse.statusCode(), errorBody))));
    }

    /**
     * Build the price calculation prompt with ingredient details.
     */
    private String buildPriceCalculationPrompt(String foodName, Map<String, Map<String, Object>> ingredientDetails) {
        StringBuilder ingredientData = new StringBuilder();

        ingredientDetails.forEach((ingredient, details) -> {
            ingredientData.append("• ").append(ingredient).append("\n");
            ingredientData.append("  Produk: ").append(details.get("name")).append("\n");
            ingredientData.append("  Kemasan: ").append(details.get("quantity"))
                    .append(" seharga Rp ").append(String.format("%.0f", (Double) details.get("price"))).append("\n");

            if (details.get("pricePerGram") != null) {
                ingredientData.append("  Harga per gram: Rp ")
                        .append(String.format("%.2f", (Double) details.get("pricePerGram"))).append("\n");
            }
            ingredientData.append("\n");
        });

        return String.format(PRICE_CALCULATION_PROMPT_TEMPLATE, foodName, ingredientData.toString());
    }

    /**
     * Build legacy price calculation prompt.
     */
    private String buildLegacyPricePrompt(String foodName, Map<String, Double> ingredientPrices) {
        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("Berdasarkan bahan-bahan dan harga berikut, hitung total harga untuk satu porsi standar ")
                .append(foodName)
                .append(". Asumsikan jumlah yang wajar untuk setiap bahan jika tidak disebutkan.\n\n");

        promptBuilder.append("Harga Bahan:\n");
        ingredientPrices.forEach((ingredient, price) ->
                promptBuilder.append("- ").append(ingredient).append(": ")
                        .append(String.format("%.2f", price)).append("\n"));

        promptBuilder.append("\nBerikan hanya total harga akhir, dalam format numerik, tanpa simbol mata uang atau teks tambahan.");

        return promptBuilder.toString();
    }

    /**
     * Get the appropriate API URL for price calculation.
     */
    private String getPriceCalculationApiUrl() {
        return geminiPriceCalcApiUrl.isEmpty() ? geminiApiUrl : geminiPriceCalcApiUrl;
    }

    /**
     * Extract response text from Gemini API response.
     */
    private String extractResponseText(GeminiResponse response, String context) {
        return Optional.ofNullable(response)
                .map(GeminiResponse::getCandidates)
                .filter(candidates -> !candidates.isEmpty())
                .map(candidates -> candidates.get(0))
                .map(GeminiResponse.Candidate::getContent)
                .map(GeminiResponse.Content::getParts)
                .filter(parts -> !parts.isEmpty())
                .map(parts -> parts.get(0))
                .map(GeminiResponse.Part::getText)
                .orElse("Tidak dapat mengambil " + context + ". Silakan coba lagi.");
    }

    /**
     * Process price calculation response from Gemini.
     */
    private Map<String, Object> processPriceCalculationResponse(GeminiResponse response, String foodName) {
        String geminiText = extractResponseText(response, "price calculation for " + foodName);

        Double numericPrice = extractPriceFromText(geminiText);
        String priceText = formatPrice(numericPrice);
        String accuracy = extractAccuracyFromText(geminiText);

        Map<String, Object> result = new HashMap<>();
        result.put("totalPrice", numericPrice);
        result.put("priceText", priceText);
        result.put("calculation", geminiText);
        result.put("accuracy", accuracy);

        return result;
    }

    /**
     * Extract numeric price from Gemini's text response.
     */
    private Double extractPriceFromText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0.0;
        }

        for (Pattern pattern : PRICE_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                try {
                    String priceStr = matcher.group(1)
                            .replaceAll("[,\\.](?=\\d{3})", "")
                            .replace(",", ".");
                    return Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    logger.warn("Failed to parse price from: {}", matcher.group(1));
                }
            }
        }

        return 0.0;
    }

    /**
     * Format price for display.
     */
    private String formatPrice(Double price) {
        if (price == null || price == 0.0) {
            return "Rp 0";
        }
        return "Rp " + String.format("%,.0f", price);
    }

    /**
     * Extract accuracy assessment from Gemini's response.
     */
    private String extractAccuracyFromText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "Penilaian akurasi tidak tersedia.";
        }

        String[] sentences = text.split("\\.");

        // Look for accuracy-related sentences
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            if (containsAccuracyKeywords(lower)) {
                return sentence.trim() + ".";
            }
        }

        // Return last sentence as fallback
        if (sentences.length > 1) {
            return sentences[sentences.length - 1].trim() + ".";
        }

        return "Perkiraan harga berdasarkan data produk yang tersedia.";
    }

    /**
     * Check if sentence contains accuracy-related keywords.
     */
    private boolean containsAccuracyKeywords(String sentence) {
        String[] keywords = {"akurasi", "perkiraan", "kira-kira", "catatan", "keterbatasan", "aktual", "accuracy", "estimate", "approximate"};
        return Arrays.stream(keywords).anyMatch(sentence::contains);
    }

    /**
     * Create empty price result for error cases.
     */
    private Map<String, Object> createEmptyPriceResult(String calculation, String accuracy) {
        Map<String, Object> result = new HashMap<>();
        result.put("totalPrice", 0.0);
        result.put("priceText", "Rp 0");
        result.put("calculation", calculation);
        result.put("accuracy", accuracy);
        return result;
    }

    /**
     * Handle errors in ingredients extraction.
     */
    private Mono<String> handleIngredientsError(Throwable error, String foodName) {
        logger.error("Error getting ingredients for {}: {}", foodName, error.getMessage());
        return Mono.just("Error berkomunikasi dengan Gemini API untuk bahan-bahan: " + error.getMessage());
    }

    /**
     * Handle errors in price calculation.
     */
    private Mono<Map<String, Object>> handlePriceCalculationError(Throwable error, String foodName) {
        logger.error("Error calculating price for {}: {}", foodName, error.getMessage());
        return Mono.just(createEmptyPriceResult(
                "Error menghitung harga: " + error.getMessage(),
                "Perhitungan gagal karena error API."));
    }
}
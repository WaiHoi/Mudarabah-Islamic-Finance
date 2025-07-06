package net.lab.controller;

import net.lab.dto.DishPriceEstimateResponse;
import net.lab.dto.IngredientPriceDetail;
import net.lab.products.dto.Product;
import net.lab.service.FlowControlService;
import net.lab.service.GeminiService;
import net.lab.service.IngredientMappingService;
import net.lab.service.ProductApiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.web.context.request.async.DeferredResult;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;

/**
 * REST Controller for food cost estimation functionality.
 * FIXED VERSION - Enhanced timeout handling and performance optimization
 */
@RestController
@RequestMapping("/costPerMeal")
public class FoodController {

    private static final Logger logger = LoggerFactory.getLogger(FoodController.class);
    private static final Pattern FOOD_NAME_PATTERN = Pattern.compile("\"foodName\"\\s*:\\s*\"([^\"]+)\"");
    private static final double EXPENSIVE_ITEM_THRESHOLD_PER_GRAM = 1000.0;

    private final GeminiService geminiService;
    private final ProductApiService productApiService;
    private final IngredientMappingService ingredientMappingService;
    private final FlowControlService flowControlService;
    private final ObjectMapper objectMapper;

    public FoodController(GeminiService geminiService,
                          ProductApiService productApiService,
                          IngredientMappingService ingredientMappingService,
                          FlowControlService flowControlService,
                          ObjectMapper objectMapper) {
        this.geminiService = geminiService;
        this.productApiService = productApiService;
        this.ingredientMappingService = ingredientMappingService;
        this.flowControlService = flowControlService;
        this.objectMapper = objectMapper;
    }

    /**
     * Extract ingredients for a given food name.
     */
    @PostMapping("/ingredients")
    public Mono<ResponseEntity<String>> getFoodIngredients(@RequestBody String foodName) {
        String cleanFoodName = extractFoodName(foodName);

        if (isInvalidFoodName(cleanFoodName)) {
            return Mono.just(ResponseEntity.badRequest().body("Food name cannot be empty."));
        }

        return geminiService.getIngredients(cleanFoodName)
                .map(ResponseEntity::ok);
    }

    /**
     * UPDATED: Main price endpoint to use multi-shop processing
     */
    @PostMapping("/price")
    public DeferredResult<ResponseEntity<Map<String, Object>>> getFoodPriceEstimate(@RequestBody Map<String, String> request) {
        String foodName = request.get("foodName");
        if (foodName == null || foodName.trim().isEmpty()) {
            foodName = extractFoodName(request.toString());
        }

        final String cleanFoodName = foodName;

        if (isInvalidFoodName(cleanFoodName)) {
            DeferredResult<ResponseEntity<Map<String, Object>>> immediateResult = new DeferredResult<>();
            Map<String, Object> errorResponse = createErrorMap(cleanFoodName, "Food name cannot be empty.");
            immediateResult.setResult(ResponseEntity.badRequest().body(errorResponse));
            return immediateResult;
        }

        logger.info("🚀 MULTI-SHOP Processing: {}", cleanFoodName);

        // Create DeferredResult with 4-minute timeout
        DeferredResult<ResponseEntity<Map<String, Object>>> deferredResult =
                new DeferredResult<>(240000L);

        // Set timeout handler
        deferredResult.onTimeout(() -> {
            logger.warn("⏰ TIMEOUT for: {}", cleanFoodName);
            Map<String, Object> timeoutResponse = createErrorMap(cleanFoodName,
                    "Processing timeout after 4 minutes. Please try with a simpler dish.");
            deferredResult.setResult(ResponseEntity.status(408).body(timeoutResponse));
        });

        // Set error handler
        deferredResult.onError((error) -> {
            logger.error("❌ ERROR for {}: {}", cleanFoodName, error.getMessage());
            Map<String, Object> errorResponse = createErrorMap(cleanFoodName, error.getMessage());
            deferredResult.setResult(ResponseEntity.status(500).body(errorResponse));
        });

        // Process asynchronously with multi-shop support
        CompletableFuture.supplyAsync(() -> {
            try {
                return processMenuItemWithMultiShopDisplay(cleanFoodName);
            } catch (Exception e) {
                logger.error("❌ Processing error for {}: {}", cleanFoodName, e.getMessage());
                throw new RuntimeException(e);
            }
        }, ForkJoinPool.commonPool()).whenComplete((result, throwable) -> {
            if (throwable != null) {
                logger.error("❌ Async error: {}", throwable.getMessage());
                Map<String, Object> errorResponse = createErrorMap(cleanFoodName, throwable.getMessage());
                deferredResult.setResult(ResponseEntity.status(500).body(errorResponse));
            } else {
                deferredResult.setResult(ResponseEntity.ok(result));
            }
        });

        return deferredResult;
    }

    /**
     * NEW: Optimized processing method that handles timeouts better
     */
    private Map<String, Object> processMenuItemOptimized(String foodName) {
        logger.info("🔄 Starting optimized processing for: {}", foodName);

        try {
            // Step 1: Get ingredients with timeout
            List<String> ingredients = getIngredientsWithTimeout(foodName);
            if (ingredients.isEmpty()) {
                return createErrorMap(foodName, "Could not extract ingredients for this dish.");
            }

            logger.info("📋 Found {} ingredients: {}", ingredients.size(), ingredients);

            List<String> limitedIngredients = ingredients.stream()
                    .collect(Collectors.toList());

            if (limitedIngredients.size() < ingredients.size()) {
                logger.info("⚠️ Limited ingredients from {} to {} to prevent timeout",
                        ingredients.size(), limitedIngredients.size());
            }

            // Step 3: Process ingredients with parallel approach
            List<IngredientPriceDetail> priceDetails = processIngredientsParallel(limitedIngredients);

            // Step 4: Calculate final price
            if (priceDetails.isEmpty()) {
                return createPartialResultMap(foodName, limitedIngredients, Collections.emptyList(),
                        "No pricing information found for any ingredients.");
            }

            double totalCost = priceDetails.stream()
                    .mapToDouble(IngredientPriceDetail::getFoundPrice)
                    .sum();

            // Step 5: Build success response
            Map<String, Object> response = new HashMap<>();
            response.put("foodName", foodName);
            response.put("status", "success");
            response.put("totalIngredients", limitedIngredients.size());
            response.put("foundPricing", priceDetails.size());
            response.put("ingredients", priceDetails.stream()
                    .collect(Collectors.toMap(
                            IngredientPriceDetail::getIngredientName,
                            detail -> Map.of(
                                    "price", detail.getFoundPrice(),
                                    "product", detail.getProductName(),
                                    "shop", detail.getShopName() != null ? detail.getShopName() : "Unknown"
                            )
                    )));
            response.put("totalCost", totalCost);
            response.put("totalCostFormatted", String.format("Rp %,.0f", totalCost));
            response.put("currency", "IDR");
            response.put("timestamp", System.currentTimeMillis());
            response.put("accuracy", String.format("Found pricing for %d out of %d ingredients",
                    priceDetails.size(), limitedIngredients.size()));
            response.put("message", "✅ Processing completed successfully");

            logger.info("🎯 Completed processing for {}: Rp {}", foodName, String.format("%,.0f", totalCost));
            return response;

        } catch (Exception e) {
            logger.error("💥 Error in optimized processing: {}", e.getMessage());
            return createErrorMap(foodName, "Processing error: " + e.getMessage());
        }
    }

    /**
     * NEW: Get ingredients with timeout protection
     */
    private List<String> getIngredientsWithTimeout(String foodName) {
        try {
            String ingredientsString = geminiService.getIngredients(foodName)
                    .timeout(Duration.ofSeconds(30))
                    .onErrorReturn("Error retrieving ingredients")
                    .block();

            if (ingredientsString == null || ingredientsString.startsWith("Error")) {
                return Collections.emptyList();
            }

            return parseIngredients(ingredientsString).stream()
                    .filter(this::isValidIngredient)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            logger.warn("Error getting ingredients: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * NEW: Process ingredients in parallel with timeout protection
     */
    private List<IngredientPriceDetail> processIngredientsParallel(List<String> ingredients) {
        List<IngredientPriceDetail> results = Collections.synchronizedList(new ArrayList<>());

        // Process up to 4 ingredients in parallel
        List<CompletableFuture<Void>> futures = ingredients.stream()
                .map(ingredient -> CompletableFuture.runAsync(() -> {
                    try {
                        IngredientPriceDetail detail = findBestProductForIngredientOptimized(ingredient);
                        if (detail != null) {
                            results.add(detail);
                            logger.info("✅ Found price for: {} -> {}", ingredient, detail.getProductName());
                        }
                    } catch (Exception e) {
                        logger.warn("❌ Failed to process ingredient {}: {}", ingredient, e.getMessage());
                    }
                }, ForkJoinPool.commonPool()))
                .collect(Collectors.toList());

        // Wait for all to complete with timeout
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                    .get(120, java.util.concurrent.TimeUnit.SECONDS); // 2 minute timeout for all ingredients
        } catch (Exception e) {
            logger.warn("Some ingredient processing timed out or failed: {}", e.getMessage());
        }

        return new ArrayList<>(results);
    }

    /**
     * NEW: Optimized ingredient processing
     */
    private IngredientPriceDetail findBestProductForIngredientOptimized(String ingredient) {
        try {
            List<String> searchTerms = ingredientMappingService.getSearchTermsForIngredient(ingredient);
            if (searchTerms.isEmpty()) {
                return null;
            }

            // Use only the first search term to reduce API calls
            String primaryTerm = searchTerms.get(0);

            List<Product> products = productApiService.searchProducts(primaryTerm)
                    .timeout(Duration.ofSeconds(20)) // 20 second timeout per search
                    .onErrorReturn(Collections.emptyList())
                    .block();

            if (products == null || products.isEmpty()) {
                return null;
            }

            List<Product> validProducts = filterValidProducts(products, ingredient);
            Optional<Product> bestProduct = productApiService.findBestProduct(validProducts);

            return bestProduct.map(product -> createIngredientDetail(ingredient, product))
                    .orElse(null);

        } catch (Exception e) {
            logger.warn("Error processing ingredient {}: {}", ingredient, e.getMessage());
            return null;
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Cost Per Meal API is running - FIXED VERSION");
    }

    /**
     * LEGACY: Main price estimation workflow (keep for backward compatibility but not recommended)
     */
    private Mono<ResponseEntity<DishPriceEstimateResponse>> estimateFoodPrice(String foodName) {
        return geminiService.getIngredients(foodName)
                .flatMap(ingredientsString -> processIngredients(foodName, ingredientsString))
                .onErrorResume(error -> handleEstimationError(foodName, error));
    }

    /**
     * Process ingredients string and calculate prices.
     */
    private Mono<ResponseEntity<DishPriceEstimateResponse>> processIngredients(String foodName, String ingredientsString) {
        if (isIngredientsError(ingredientsString)) {
            return Mono.just(ResponseEntity.status(500)
                    .body(createErrorResponse(foodName, ingredientsString, "Could not retrieve ingredients.", 0)));
        }

        List<String> rawIngredients = parseIngredients(ingredientsString);

        List<String> validIngredients = rawIngredients.stream()
                .filter(ingredient -> ingredient != null && !ingredient.trim().isEmpty())
                .map(String::trim)
                .filter(this::isValidIngredient)
                .distinct()
                .collect(Collectors.toList());

        logger.info("🔍 INGREDIENT FILTERING: {} raw → {} valid (limited to 5)",
                rawIngredients.size(), validIngredients.size());

        if (validIngredients.isEmpty()) {
            return Mono.just(ResponseEntity.ok()
                    .body(createErrorResponse(foodName,
                            "No valid ingredients found after filtering.",
                            "All ingredients were invalid.", rawIngredients.size())));
        }

        logger.info("🚀 PROCESSING {} valid ingredients for {}", validIngredients.size(), foodName);
        return calculatePricesForIngredientsOptimized(foodName, validIngredients);
    }

    /**
     * FIXED: Calculate prices with reduced delays and timeouts
     */
    private Mono<ResponseEntity<DishPriceEstimateResponse>> calculatePricesForIngredientsOptimized(
            String foodName, List<String> ingredients) {

        final int totalIngredientsSearched = ingredients.size();

        logger.info("🎯 OPTIMIZED PROCESSING: {} ingredients for {}", totalIngredientsSearched, foodName);

        // Process ingredients with SHORTER delays - reduced from 3 seconds to 1 second
        Flux<IngredientPriceDetail> ingredientDetailsFlux = Flux.fromIterable(ingredients)
                .index()
                .concatMap(indexed -> {
                    String ingredient = indexed.getT2();
                    long index = indexed.getT1();

                    logger.info("🚀 Processing ingredient #{}: {} (waiting 1 second)", index + 1, ingredient);

                    return Mono.delay(Duration.ofSeconds(1)) // REDUCED: 1 second delay instead of 3
                            .then(findBestProductForIngredientWithControlOptimized(ingredient))
                            .doOnSuccess(detail -> {
                                if (detail != null) {
                                    logger.info("✅ SUCCESS #{}: {} -> {}", index + 1, ingredient, detail.getProductName());
                                } else {
                                    logger.warn("❌ NO RESULT #{}: {}", index + 1, ingredient);
                                }
                            })
                            .onErrorResume(error -> {
                                logger.error("💥 ERROR #{}: {} - {}", index + 1, ingredient, error.getMessage());
                                return Mono.empty();
                            });
                });

        return ingredientDetailsFlux
                .filter(detail -> detail != null)
                .collectList()
                .timeout(Duration.ofMinutes(3)) // REDUCED: 3 minute timeout instead of 10
                .flatMap(details -> {
                    logger.info("🏁 COMPLETED: Found {} products out of {} ingredients", details.size(), totalIngredientsSearched);
                    return generateFinalResponse(foodName, details, totalIngredientsSearched);
                })
                .defaultIfEmpty(ResponseEntity.ok()
                        .body(createErrorResponse(foodName, "No product prices could be retrieved after processing.",
                                "All ingredient searches failed or timed out.", totalIngredientsSearched)));
    }

    /**
     * FIXED: Find the best product with shorter timeouts
     */
    private Mono<IngredientPriceDetail> findBestProductForIngredientWithControlOptimized(String ingredient) {
        List<String> searchTerms = ingredientMappingService.getSearchTermsForIngredient(ingredient);

        // OPTIMIZED: Use only first search term to reduce processing time
        List<String> limitedSearchTerms = searchTerms.stream().limit(1).collect(Collectors.toList());

        return searchMultipleTermsWithControl(limitedSearchTerms, ingredient)
                .flatMap(products -> selectBestProduct(products, ingredient))
                .map(product -> createIngredientDetail(ingredient, product))
                .onErrorResume(error -> {
                    logger.warn("Error fetching product for {}: {}", ingredient, error.getMessage());
                    return Mono.empty();
                });
    }

    // ==================== UTILITY METHODS ====================

    /**
     * NEW: Create error response map
     */
    private Map<String, Object> createErrorMap(String foodName, String errorMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("foodName", foodName);
        response.put("status", "error");
        response.put("error", errorMessage);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    /**
     * NEW: Create partial result map
     */
    private Map<String, Object> createPartialResultMap(String foodName, List<String> ingredients,
                                                       List<IngredientPriceDetail> priceDetails, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("foodName", foodName);
        response.put("status", "partial");
        response.put("totalIngredients", ingredients.size());
        response.put("foundPricing", priceDetails.size());
        response.put("ingredients", ingredients);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    /**
     * Extract food name from various input formats (JSON or plain text).
     */
    private String extractFoodName(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }

        try {
            JsonNode jsonNode = objectMapper.readTree(input);

            if (jsonNode.has("foodName")) {
                return jsonNode.get("foodName").asText();
            } else if (jsonNode.has("productName")) {
                return jsonNode.get("productName").asText();
            } else if (jsonNode.isTextual()) {
                return jsonNode.asText();
            }
        } catch (Exception e) {
            logger.debug("Input is not valid JSON, treating as plain string: {}", input);
        }

        return extractFoodNameFromMalformedJson(input);
    }

    /**
     * Extract food name from malformed JSON as fallback.
     */
    private String extractFoodNameFromMalformedJson(String input) {
        String cleaned = input.replaceAll("^\"|\"$", "").trim();

        if (cleaned.startsWith("{") && cleaned.contains("foodName")) {
            Matcher matcher = FOOD_NAME_PATTERN.matcher(cleaned);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }

        return cleaned;
    }

    /**
     * Parse ingredients from Gemini response string.
     */
    private List<String> parseIngredients(String ingredientsString) {
        return Arrays.stream(ingredientsString.split("\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .filter(s -> !s.toLowerCase().contains("optional"))
                .collect(Collectors.toList());
    }

    /**
     * ENHANCED: Ingredient validation with better filtering
     */
    private boolean isValidIngredient(String ingredient) {
        String lower = ingredient.toLowerCase();

        // Filter out ONLY pure numbers like "1", "2", "10" etc.
        if (ingredient.matches("^\\d+$")) {
            logger.debug("❌ FILTERED NUMBER: '{}'", ingredient);
            return false;
        }

        // Filter out too short ingredients (but keep meaningful short words)
        if (ingredient.length() <= 1) {
            logger.debug("❌ FILTERED TOO SHORT: '{}'", ingredient);
            return false;
        }

        // Filter out ONLY standalone measurement units
        if (lower.matches("^(ml|gr|kg|tbsp|tsp|cup|cups|liter|sdm|sdt|pcs|buah|lembar|siung|biji)$")) {
            logger.debug("❌ FILTERED MEASUREMENT: '{}'", ingredient);
            return false;
        }

        // Filter out ONLY obvious non-ingredient terms
        if (lower.matches("^(secukupnya|optional|sesuai|selera|taste)$")) {
            logger.debug("❌ FILTERED INVALID TERM: '{}'", ingredient);
            return false;
        }

        logger.debug("✅ VALID INGREDIENT: '{}'", ingredient);
        return true;
    }

    /**
     * Search for products using multiple search terms.
     */
    private Mono<List<Product>> searchMultipleTermsWithControl(List<String> searchTerms, String originalIngredient) {
        return Flux.fromIterable(searchTerms)
                .concatMap(term -> {
                    logger.debug("🔍 Searching term: {} (for: {})", term, originalIngredient);
                    return productApiService.searchProducts(term)
                            .timeout(Duration.ofSeconds(15)) // REDUCED: 15 second timeout per search
                            .onErrorReturn(Collections.emptyList());
                })
                .collectList()
                .map(this::flattenProductLists);
    }

    /**
     * Select the best product from available options.
     */
    private Mono<Product> selectBestProduct(List<Product> products, String ingredient) {
        if (products.isEmpty()) {
            logger.debug("No products found for: {}", ingredient);
            return Mono.empty();
        }

        List<Product> validProducts = filterValidProducts(products, ingredient);
        Optional<Product> bestProduct = productApiService.findBestProduct(validProducts);

        if (bestProduct.isEmpty()) {
            logger.debug("No suitable product found for: {}", ingredient);
            return Mono.empty();
        }

        return Mono.just(bestProduct.get());
    }

    /**
     * Filter products to remove obviously inappropriate matches.
     */
    private List<Product> filterValidProducts(List<Product> products, String ingredient) {
        return products.stream()
                .filter(p -> p.getPrice() != null && p.getPrice().getNumber() > 0)
                .filter(p -> isValidProductForIngredient(p, ingredient))
                .collect(Collectors.toList());
    }

    /**
     * Validate if a product is appropriate for the given ingredient.
     */
    private boolean isValidProductForIngredient(Product product, String ingredient) {
        String productName = product.getName().toLowerCase();
        String ingredientLower = ingredient.toLowerCase();

        // Exclude products that are obviously wrong category
        if (isWrongCategory(productName, ingredientLower)) {
            return false;
        }

        // Exclude extremely expensive items (likely wrong products)
        return !isExtremelyExpensive(product);
    }

    /**
     * Check if product belongs to wrong category for the ingredient.
     */
    private boolean isWrongCategory(String productName, String ingredient) {
        return (productName.contains("roll") && ingredient.contains("egg") && !productName.contains("egg roll")) ||
                (productName.contains("tuna") && ingredient.contains("oil") && !ingredient.contains("tuna")) ||
                ((productName.contains("seasoning") || productName.contains("bumbu")) &&
                        (ingredient.contains("rice") || ingredient.contains("beef")));
    }

    /**
     * Check if product is extremely expensive (likely wrong match).
     */
    private boolean isExtremelyExpensive(Product product) {
        return product.getPricePerGram() != null &&
                product.getPricePerGram() > EXPENSIVE_ITEM_THRESHOLD_PER_GRAM;
    }

    /**
     * Create ingredient detail from product information.
     */
    private IngredientPriceDetail createIngredientDetail(String ingredient, Product product) {
        IngredientPriceDetail detail = new IngredientPriceDetail();

        detail.setIngredientName(ingredient);
        detail.setFoundPrice(product.getPrice().getNumber());
        detail.setProductName(product.getName());

        if (product.getShop() != null) {
            detail.setShopName(product.getShop().getName());
            detail.setShopCity(product.getShop().getCity());
        }

        enrichWithQuantityInfo(detail, product);
        enrichWithAdditionalInfo(detail, product);

        return detail;
    }

    /**
     * Enrich detail with quantity information.
     */
    private void enrichWithQuantityInfo(IngredientPriceDetail detail, Product product) {
        if (product.getQuantity() != null) {
            detail.setQuantity(product.getQuantity().getDisplayText());
            detail.setQuantityAmount(product.getQuantity().getAmount());
            detail.setQuantityUnit(product.getQuantity().getUnit());
            detail.setGramEquivalent(product.getQuantity().getGramEquivalent());
            detail.setIsWeightBased(product.getQuantity().isWeightBased());
        }

        if (product.getPricePerGram() != null) {
            detail.setPricePerGram(product.getPricePerGram());
            detail.setPricePerGramText("Rp " + String.format("%.2f", product.getPricePerGram()) + "/gram");
        }
    }

    /**
     * Enrich detail with additional product information.
     */
    private void enrichWithAdditionalInfo(IngredientPriceDetail detail, Product product) {
        detail.setDescription(product.getDescription());
        detail.setRating(product.getRating());
        detail.setSoldCount(product.getSoldCount());
    }

    /**
     * Generate final response with price calculation.
     */
    private Mono<ResponseEntity<DishPriceEstimateResponse>> generateFinalResponse(
            String foodName, List<IngredientPriceDetail> details, int totalSearched) {

        if (details.isEmpty()) {
            return Mono.just(ResponseEntity.ok()
                    .body(createErrorResponse(foodName, "No prices found for any ingredients.",
                            "No product data available.", totalSearched)));
        }

        logger.info("Found pricing for {}/{} ingredients for {}", details.size(), totalSearched, foodName);

        Map<String, Map<String, Object>> detailedInfo = createDetailedIngredientInfo(details);

        return geminiService.calculateDishPriceWithDetails(foodName, detailedInfo)
                .map(geminiResult -> createSuccessResponse(foodName, details, totalSearched, geminiResult));
    }

    /**
     * Create detailed ingredient information map for Gemini.
     */
    private Map<String, Map<String, Object>> createDetailedIngredientInfo(List<IngredientPriceDetail> details) {
        Map<String, Map<String, Object>> detailedInfo = new HashMap<>();

        for (IngredientPriceDetail detail : details) {
            detailedInfo.put(detail.getIngredientName(), createProductInfoMap(detail));
        }

        return detailedInfo;
    }

    /**
     * Create product information map from ingredient detail.
     */
    private Map<String, Object> createProductInfoMap(IngredientPriceDetail detail) {
        Map<String, Object> info = new HashMap<>();

        info.put("name", detail.getProductName());
        info.put("price", detail.getFoundPrice());
        info.put("priceText", detail.getFormattedPrice());

        addQuantityInfo(info, detail);
        addShopInfo(info, detail);
        addAdditionalInfo(info, detail);

        return info;
    }

    /**
     * Add quantity information to product info map.
     */
    private void addQuantityInfo(Map<String, Object> info, IngredientPriceDetail detail) {
        if (detail.getQuantity() != null) {
            info.put("quantity", detail.getQuantity());
            info.put("quantityAmount", detail.getQuantityAmount());
            info.put("quantityUnit", detail.getQuantityUnit());
            info.put("isWeightBased", detail.getIsWeightBased());

            if (detail.getGramEquivalent() != null) {
                info.put("gramEquivalent", detail.getGramEquivalent());
            }
        }

        if (detail.getPricePerGram() != null) {
            info.put("pricePerGram", detail.getPricePerGram());
            info.put("pricePerGramText", detail.getPricePerGramText());
        }
    }

    /**
     * Add shop information to product info map.
     */
    private void addShopInfo(Map<String, Object> info, IngredientPriceDetail detail) {
        if (detail.getShopName() != null) {
            info.put("shopName", detail.getShopName());
            if (detail.getShopCity() != null) {
                info.put("shopCity", detail.getShopCity());
            }
        }
    }

    /**
     * Add additional product information to map.
     */
    private void addAdditionalInfo(Map<String, Object> info, IngredientPriceDetail detail) {
        if (detail.getDescription() != null && !detail.getDescription().isEmpty()) {
            info.put("description", detail.getDescription());
        }

        if (detail.getRating() != null && detail.getRating() > 0) {
            info.put("rating", detail.getRating());
        }

        if (detail.getSoldCount() != null && detail.getSoldCount() > 0) {
            info.put("soldCount", detail.getSoldCount());
        }
    }

    // ==================== HELPER METHODS ====================

    private boolean isInvalidFoodName(String foodName) {
        return foodName == null || foodName.trim().isEmpty();
    }

    private boolean isIngredientsError(String ingredientsString) {
        return ingredientsString.startsWith("Error") ||
                ingredientsString.contains("Could not retrieve ingredients");
    }

    private List<Product> flattenProductLists(List<List<Product>> listOfLists) {
        return listOfLists.stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    private DishPriceEstimateResponse createErrorResponse(String foodName, String message,
                                                          String accuracy, int totalSearched) {
        return new DishPriceEstimateResponse(foodName, Collections.emptyList(),
                0.0, "Rp 0", message, accuracy, totalSearched);
    }

    private ResponseEntity<DishPriceEstimateResponse> createSuccessResponse(
            String foodName, List<IngredientPriceDetail> details,
            int totalSearched, Map<String, Object> geminiResult) {

        Double totalPrice = (Double) geminiResult.get("totalPrice");
        String priceText = (String) geminiResult.get("priceText");
        String calculation = (String) geminiResult.get("calculation");
        String accuracy = (String) geminiResult.get("accuracy");

        DishPriceEstimateResponse response = new DishPriceEstimateResponse(
                foodName, details, totalPrice, priceText, calculation, accuracy, totalSearched);

        logger.info("Price estimation completed for {}: {} ({}/{} ingredients found)",
                foodName, priceText, details.size(), totalSearched);

        return ResponseEntity.ok(response);
    }

    private Mono<ResponseEntity<DishPriceEstimateResponse>> handleEstimationError(String foodName, Throwable error) {
        logger.error("🚨 ESTIMATION ERROR for {}: {}", foodName, error.getMessage());

        return Mono.just(ResponseEntity.ok()
                .body(createErrorResponse(foodName,
                        "Price estimation encountered errors: " + error.getMessage(),
                        "Partial calculation due to API timeouts.", 0)));
    }

    /**
     * QUICK TEST - Health check with more info
     */
    @GetMapping("/test/quick")
    public ResponseEntity<Map<String, Object>> quickTest() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Cost Per Meal API");
        response.put("version", "TIMEOUT-FIXED-OPTIMIZED");
        response.put("message", "✅ Service is running with enhanced timeout protection");
        response.put("timestamp", System.currentTimeMillis());
        response.put("optimizations", Arrays.asList(
                "4-minute timeout protection",
                "Parallel ingredient processing",
                "Limited ingredients (max 8)",
                "Reduced API delays",
                "Better error handling",
                "DeferredResult implementation"
        ));
        response.put("availableEndpoints", Arrays.asList(
                "POST /costPerMeal/price - Timeout-safe processing (RECOMMENDED)",
                "GET /costPerMeal/test/quick - Quick test",
                "GET /costPerMeal/health - Health check"
        ));

        return ResponseEntity.ok(response);
    }

    // Add these methods to your existing FoodController.java

    /**
     * ENHANCED: Main processing method with multi-shop display + best price selection
     */
    private Map<String, Object> processMenuItemWithMultiShopDisplay(String foodName) {
        logger.info("🔄 Starting multi-shop processing for: {}", foodName);

        try {
            // Step 1: Get ingredients
            List<String> ingredients = getIngredientsWithTimeout(foodName);
            if (ingredients.isEmpty()) {
                return createErrorMap(foodName, "Could not extract ingredients for this dish.");
            }

            // Step 2: NO MORE LIMITING - Process ALL ingredients
            logger.info("📋 Processing ALL {} ingredients: {}", ingredients.size(), ingredients);

            // Step 3: Find top 3 shops for each ingredient (use 'ingredients' not 'limitedIngredients')
            Map<String, List<IngredientPriceDetail>> allShopsPerIngredient = findTop3ShopsForAllIngredients(ingredients);

            // Step 4: Select best shop for each ingredient (for Gemini calculation)
            Map<String, IngredientPriceDetail> bestShopsPerIngredient = selectBestShopPerIngredient(allShopsPerIngredient);

            // Step 5: Send best prices to Gemini for dish cost calculation
            Map<String, Object> geminiResult = calculateDishCostWithGemini(foodName, bestShopsPerIngredient);

            // Step 6: Build comprehensive response
            return buildMultiShopResponse(foodName, allShopsPerIngredient, bestShopsPerIngredient, geminiResult, ingredients.size());

        } catch (Exception e) {
            logger.error("💥 Error in multi-shop processing: {}", e.getMessage());
            return createErrorMap(foodName, "Processing error: " + e.getMessage());
        }
    }

    /**
     * NEW: Find top 3 shops for all ingredients
     */
    private Map<String, List<IngredientPriceDetail>> findTop3ShopsForAllIngredients(List<String> ingredients) {
        Map<String, List<IngredientPriceDetail>> allShops = new ConcurrentHashMap<>();

        // Process ingredients in parallel
        List<CompletableFuture<Void>> futures = ingredients.stream()
                .map(ingredient -> CompletableFuture.runAsync(() -> {
                    try {
                        List<IngredientPriceDetail> top3Shops = findTop3ShopsForIngredient(ingredient);
                        if (!top3Shops.isEmpty()) {
                            allShops.put(ingredient, top3Shops);
                            logger.info("✅ Found {} shops for: {}", top3Shops.size(), ingredient);
                        }
                    } catch (Exception e) {
                        logger.warn("❌ Failed to process ingredient {}: {}", ingredient, e.getMessage());
                    }
                }, ForkJoinPool.commonPool()))
                .collect(Collectors.toList());

        // Wait for completion
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                    .get(90, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("Some ingredient processing timed out: {}", e.getMessage());
        }

        return allShops;
    }

    /**
     * NEW: Find top 3 shops for a single ingredient
     */
    private List<IngredientPriceDetail> findTop3ShopsForIngredient(String ingredient) {
        try {
            List<String> searchTerms = ingredientMappingService.getSearchTermsForIngredient(ingredient);
            if (searchTerms.isEmpty()) {
                return Collections.emptyList();
            }

            String primaryTerm = searchTerms.get(0);

            List<Product> products = productApiService.searchProducts(primaryTerm)
                    .timeout(Duration.ofSeconds(20))
                    .onErrorReturn(Collections.emptyList())
                    .block();

            if (products == null || products.isEmpty()) {
                return Collections.emptyList();
            }

            // Filter and sort products
            List<Product> validProducts = filterValidProducts(products, ingredient);
            List<Product> top3Products = selectTop3Products(validProducts);

            // Create details with ranking
            List<IngredientPriceDetail> result = new ArrayList<>();
            for (int i = 0; i < top3Products.size(); i++) {
                Product product = top3Products.get(i);
                IngredientPriceDetail detail = createIngredientDetailWithRank(ingredient, product, i + 1);
                result.add(detail);
            }

            return result;

        } catch (Exception e) {
            logger.warn("Error finding shops for {}: {}", ingredient, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * NEW: Select top 3 products based on price and quality
     */
    private List<Product> selectTop3Products(List<Product> products) {
        if (products.isEmpty()) {
            return Collections.emptyList();
        }

        // Sort by multiple criteria for best selection
        return products.stream()
                .sorted((p1, p2) -> {
                    // Primary: Price per gram (if available)
                    if (p1.getPricePerGram() != null && p2.getPricePerGram() != null) {
                        return Double.compare(p1.getPricePerGram(), p2.getPricePerGram());
                    }

                    // Secondary: Total price
                    int priceComparison = Double.compare(p1.getPrice().getNumber(), p2.getPrice().getNumber());
                    if (priceComparison != 0) {
                        return priceComparison;
                    }

                    // Tertiary: Rating (higher is better)
                    if (p1.getRating() != null && p2.getRating() != null) {
                        return Double.compare(p2.getRating(), p1.getRating());
                    }

                    return 0;
                })
                .limit(1) // LIMIT SHOPS PRINTED
                .collect(Collectors.toList());
    }

    /**
     * NEW: Create ingredient detail with rank and visual indicators
     */
    private IngredientPriceDetail createIngredientDetailWithRank(String ingredient, Product product, int rank) {
        IngredientPriceDetail detail = createIngredientDetail(ingredient, product);

        // Add rank indicators
        String rankEmoji = getRankEmoji(rank);
        String rankLabel = getRankLabel(rank);

        // Enhanced description with ranking
        String originalDesc = detail.getDescription() != null ? detail.getDescription() : "";
        detail.setDescription(String.format("%s %s | %s", rankEmoji, rankLabel, originalDesc));

        return detail;
    }

    /**
     * NEW: Get rank emoji and labels
     */
    private String getRankEmoji(int rank) {
        switch (rank) {
            case 1: return "🥇";
            case 2: return "🥈";
            case 3: return "🥉";
            default: return "🏪";
        }
    }

    private String getRankLabel(int rank) {
        switch (rank) {
            case 1: return "BEST PRICE";
            case 2: return "GOOD VALUE";
            case 3: return "ALTERNATIVE";
            default: return "OPTION";
        }
    }

    /**
     * NEW: Select the best shop for each ingredient (for Gemini calculation)
     */
    private Map<String, IngredientPriceDetail> selectBestShopPerIngredient(Map<String, List<IngredientPriceDetail>> allShops) {
        Map<String, IngredientPriceDetail> bestShops = new HashMap<>();

        allShops.forEach((ingredient, shops) -> {
            if (!shops.isEmpty()) {
                // Select the first shop (best ranked)
                IngredientPriceDetail bestShop = shops.get(0);
                bestShops.put(ingredient, bestShop);
                logger.info("🎯 Selected best shop for {}: {} at {}",
                        ingredient, bestShop.getProductName(), bestShop.getFormattedPrice());
            }
        });

        return bestShops;
    }

    /**
     * NEW: Calculate dish cost with Gemini using selected best prices
     */
    private Map<String, Object> calculateDishCostWithGemini(String foodName, Map<String, IngredientPriceDetail> bestShops) {
        if (bestShops.isEmpty()) {
            return Map.of(
                    "totalPrice", 0.0,
                    "priceText", "Rp 0",
                    "calculation", "No ingredient prices available",
                    "accuracy", "Cannot calculate - no pricing data"
            );
        }

        try {
            // Create detailed info for Gemini
            Map<String, Map<String, Object>> detailedInfo = new HashMap<>();

            bestShops.forEach((ingredient, detail) -> {
                Map<String, Object> info = new HashMap<>();
                info.put("name", detail.getProductName());
                info.put("price", detail.getFoundPrice());
                info.put("priceText", detail.getFormattedPrice());
                info.put("shopName", detail.getShopName());

                if (detail.getQuantity() != null) {
                    info.put("quantity", detail.getQuantity());
                    info.put("quantityAmount", detail.getQuantityAmount());
                    info.put("quantityUnit", detail.getQuantityUnit());
                }

                if (detail.getPricePerGram() != null) {
                    info.put("pricePerGram", detail.getPricePerGram());
                    info.put("pricePerGramText", detail.getPricePerGramText());
                }

                detailedInfo.put(ingredient, info);
            });

            // Send to Gemini for calculation
            return geminiService.calculateDishPriceWithDetails(foodName, detailedInfo)
                    .timeout(Duration.ofSeconds(30))
                    .onErrorReturn(Map.of(
                            "totalPrice", 0.0,
                            "priceText", "Rp 0",
                            "calculation", "Gemini calculation failed",
                            "accuracy", "Could not calculate total cost"
                    ))
                    .block();

        } catch (Exception e) {
            logger.error("Error calculating cost with Gemini: {}", e.getMessage());
            return Map.of(
                    "totalPrice", 0.0,
                    "priceText", "Rp 0",
                    "calculation", "Error: " + e.getMessage(),
                    "accuracy", "Calculation failed"
            );
        }
    }

    /**
     * NEW: Build comprehensive response with multi-shop display
     */
    private Map<String, Object> buildMultiShopResponse(String foodName,
                                                       Map<String, List<IngredientPriceDetail>> allShops,
                                                       Map<String, IngredientPriceDetail> bestShops,
                                                       Map<String, Object> geminiResult,
                                                       int totalIngredients) {

        Map<String, Object> response = new HashMap<>();

        // Basic info
        response.put("foodName", foodName);
        response.put("status", "success");
        response.put("totalIngredients", totalIngredients);
        response.put("foundPricing", allShops.size());
        response.put("timestamp", System.currentTimeMillis());

        // Gemini calculation results
        response.put("totalCost", geminiResult.get("totalPrice"));
        response.put("totalCostFormatted", geminiResult.get("priceText"));
        response.put("costCalculation", geminiResult.get("calculation"));
        response.put("costAccuracy", geminiResult.get("accuracy"));

        // Multi-shop ingredient details
        Map<String, Object> ingredientsData = new HashMap<>();
        allShops.forEach((ingredient, shops) -> {
            Map<String, Object> ingredientInfo = new HashMap<>();

            // Summary stats
            ingredientInfo.put("totalShopsFound", shops.size());
            ingredientInfo.put("priceRange", formatPriceRange(shops));
            ingredientInfo.put("selectedForCalculation", shops.get(0).getFormattedPrice());

            // Top 3 shops details
            List<Map<String, Object>> shopsDetails = shops.stream()
                    .map(this::formatShopDetail)
                    .collect(Collectors.toList());
            ingredientInfo.put("top3Shops", shopsDetails);

            ingredientsData.put(ingredient, ingredientInfo);
        });

        response.put("ingredients", ingredientsData);

        // Summary
        response.put("summary", String.format(
                "Found %d shops across %d ingredients. Total estimated cost: %s",
                allShops.values().stream().mapToInt(List::size).sum(),
                allShops.size(),
                geminiResult.get("priceText")
        ));

        return response;
    }

    /**
     * NEW: Format price range for display
     */
    private String formatPriceRange(List<IngredientPriceDetail> shops) {
        if (shops.isEmpty()) return "No prices available";

        double minPrice = shops.stream().mapToDouble(IngredientPriceDetail::getFoundPrice).min().orElse(0.0);
        double maxPrice = shops.stream().mapToDouble(IngredientPriceDetail::getFoundPrice).max().orElse(0.0);

        if (minPrice == maxPrice) {
            return String.format("Rp %,.0f", minPrice);
        } else {
            return String.format("Rp %,.0f - Rp %,.0f", minPrice, maxPrice);
        }
    }

    /**
     * NEW: Format individual shop detail
     */
    private Map<String, Object> formatShopDetail(IngredientPriceDetail detail) {
        Map<String, Object> shop = new HashMap<>();

        shop.put("rank", detail.getDescription().contains("🥇") ? 1 :
                detail.getDescription().contains("🥈") ? 2 : 3);
        shop.put("productName", detail.getProductName());
        shop.put("price", detail.getFoundPrice());
        shop.put("priceFormatted", detail.getFormattedPrice());
        shop.put("shopName", detail.getShopName());
        shop.put("shopCity", detail.getShopCity());

        if (detail.getQuantity() != null) {
            shop.put("quantity", detail.getQuantity());
        }

        if (detail.getPricePerGram() != null) {
            shop.put("pricePerGram", detail.getPricePerGram());
            shop.put("pricePerGramText", detail.getPricePerGramText());
        }

        if (detail.getRating() != null) {
            shop.put("rating", detail.getRating());
        }

        return shop;
    }

}
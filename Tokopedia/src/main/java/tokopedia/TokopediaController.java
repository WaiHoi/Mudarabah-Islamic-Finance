package tokopedia;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Semaphore;

/**
 * REST controller for Tokopedia product search and information extraction.
 *
 * <p>This controller provides endpoints for searching products on Tokopedia,
 * extracting weight information from product names, and calculating price per gram
 * ratios. It supports both filtered responses with weight extraction and full
 * raw data responses from the Tokopedia API.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Rate-limited requests to prevent overwhelming Tokopedia's API</li>
 *   <li>Batch processing of multiple ingredient searches</li>
 *   <li>Weight extraction and price per gram calculations</li>
 *   <li>Error handling and graceful degradation</li>
 *   <li>Health check endpoint for monitoring</li>
 * </ul>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@RestController
public class TokopediaController {

    /** WebClient for making HTTP requests to Tokopedia API */
    private final WebClient webClient;

    /** Configuration properties for Tokopedia API */
    private final TokopediaApiProperties apiProperties;

    /** JSON object mapper for serialization/deserialization */
    private final ObjectMapper objectMapper;

    /** Weight extraction utility component */
    private final WeightExtractor weightExtractor;

    /** Semaphore to limit concurrent requests (max 2 simultaneous) */
    private final Semaphore requestSemaphore = new Semaphore(2);

    /**
     * Constructs a new TokopediaController with required dependencies.
     *
     * @param webClient configured WebClient for API requests
     * @param apiProperties Tokopedia API configuration properties
     * @param objectMapper JSON object mapper
     * @param weightExtractor component for extracting weight information
     */
    public TokopediaController(@Qualifier("webClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper,
                               WeightExtractor weightExtractor) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
        this.weightExtractor = weightExtractor;
    }

    /**
     * Search for products with filtered response and weight extraction.
     *
     * <p>This endpoint searches for products on Tokopedia and returns filtered
     * product information including weight extraction and price per gram calculations.
     * The response includes weight extraction statistics and confidence scores.</p>
     *
     * <p>Request body should be a JSON array of ingredient objects:</p>
     * <pre>
     * [
     *   {
     *     "ingredientName": "Tomato",
     *     "tokopediaName": "tomat segar"
     *   }
     * ]
     * </pre>
     *
     * @param requestBody JSON string containing array of ingredient search requests
     * @return ResponseEntity containing filtered product data with weight information
     */
    @PostMapping(value = "/tokopedia/search",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> searchProducts(@RequestBody String requestBody) {

        // Parse the request body based on content type
        List<IngredientRequest> ingredientRequests;
        try {
            if (requestBody.trim().startsWith("[")) {
                // JSON array format
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            } else {
                // Assume it's JSON but try to parse it anyway
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            }
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Invalid request format: " + e.getMessage());
            errorResponse.put("ingredients", Collections.emptyList());
            errorResponse.put("timestamp", System.currentTimeMillis());

            return Mono.just(ResponseEntity.badRequest()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorResponse));
        }
        return Mono.fromCallable(() -> {
                    try {
                        requestSemaphore.acquire();
                        return ingredientRequests;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Request interrupted", e);
                    }
                })
                .flatMap(requests -> performBatchSearch(requests, true)) // true = apply filtering WITH weight extraction
                .doFinally(signalType -> requestSemaphore.release())
                .onErrorResume(error -> {
                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    /**
     * Search for products returning full raw data from Tokopedia API.
     *
     * <p>This endpoint returns the complete unfiltered response from Tokopedia's
     * GraphQL API without any weight extraction or filtering. Useful for debugging
     * or when full product data is needed.</p>
     *
     * <p>Request format is the same as the filtered search endpoint.</p>
     *
     * @param requestBody JSON string containing array of ingredient search requests
     * @return ResponseEntity containing full raw product data from Tokopedia
     */
    @PostMapping(value = "/tokopedia/search/full",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> searchProductsFull(@RequestBody String requestBody) {

        // Parse the request body based on content type
        List<IngredientRequest> ingredientRequests;
        try {
            if (requestBody.trim().startsWith("[")) {
                // JSON array format
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            } else {
                // Assume it's JSON but try to parse it anyway
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            }
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Invalid request format: " + e.getMessage());
            errorResponse.put("ingredients", Collections.emptyList());
            errorResponse.put("timestamp", System.currentTimeMillis());

            return Mono.just(ResponseEntity.badRequest()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorResponse));
        }
        return Mono.fromCallable(() -> {
                    try {
                        requestSemaphore.acquire();
                        return ingredientRequests;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Request interrupted", e);
                    }
                })
                .flatMap(requests -> performBatchSearch(requests, false)) // false = no filtering, RAW data only
                .doFinally(signalType -> requestSemaphore.release())
                .onErrorResume(error -> {
                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    /**
     * Performs batch search operations for multiple ingredients.
     *
     * <p>Processes each ingredient request sequentially with delays between requests
     * to avoid rate limiting. Each search is performed independently, and failures
     * for individual ingredients don't affect the overall batch operation.</p>
     *
     * @param ingredientRequests list of ingredient search requests to process
     * @param applyFiltering whether to apply filtering and weight extraction
     * @return Mono containing the batch search results
     */
    private Mono<ResponseEntity<Map<String, Object>>> performBatchSearch(List<IngredientRequest> ingredientRequests, boolean applyFiltering) {
        // Process each ingredient request sequentially with delay to avoid rate limiting
        return Flux.fromIterable(ingredientRequests)
                .concatMap(ingredient ->
                        performSingleSearch(ingredient.getTokopediaName(), applyFiltering)
                                .map(products -> createIngredientResult(ingredient, products))
                                .delayElement(Duration.ofMillis(500)) // 500ms delay between requests
                )
                .collectList()
                .map(allResults -> {
                    Map<String, Object> response = applyFiltering ?
                            createBatchSuccessResponseWithWeights(allResults) :
                            createBatchSuccessResponse(allResults);
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(response);
                });
    }

    /**
     * Performs a single product search on Tokopedia.
     *
     * <p>Makes a GraphQL request to Tokopedia's search API with appropriate headers
     * and parameters. Handles timeouts, retries, and error conditions gracefully.</p>
     *
     * @param productName the product name to search for
     * @param applyFiltering whether to apply filtering to the results
     * @return Mono containing list of product data maps
     */
    private Mono<List<Map<String, Object>>> performSingleSearch(String productName, boolean applyFiltering) {
        String requestBody = buildRequestBody(productName);

        return webClient.post()
                .uri("/graphql/SearchProductV5Query")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "*/*")
                .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Cache-Control", "no-cache")
                .header("Pragma", "no-cache")
                .header("Referer", "https://www.tokopedia.com/search?st=product&q=" + productName.replace(" ", "%20"))
                .header("Origin", "https://www.tokopedia.com")
                .header("Sec-Fetch-Dest", "empty")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-Fetch-Site", "same-site")
                .header("X-Source", "tokopedia-lite")
                .header("X-Device", "desktop-0.0")
                .header("X-Price-Center", "true")
                .header("X-Dark-Mode", "false")
                .header("X-Tkpd-Lite-Service", "zeus")
                .header("Bd-Device-Id", "6503128158113710458")
                .header("Bd-Web-Id", "6503128158113710458")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(15))
                .retryWhen(Retry.backoff(1, Duration.ofSeconds(2)))
                .map(responseStr -> {
                    List<Map<String, Object>> fullProducts = parseResponse(responseStr);
                    return applyFiltering ? filterProductFields(fullProducts) : fullProducts;
                })
                .onErrorReturn(Collections.emptyList()); // Return empty list on error instead of failing the whole batch
    }

    /**
     * Creates an ingredient result object combining the original request with search results.
     *
     * @param ingredient the original ingredient request
     * @param products the list of products found for this ingredient
     * @return Map containing ingredient information and associated products
     */
    private Map<String, Object> createIngredientResult(IngredientRequest ingredient, List<Map<String, Object>> products) {
        Map<String, Object> result = new HashMap<>();
        result.put("ingredientName", ingredient.getIngredientName());
        result.put("tokopediaName", ingredient.getTokopediaName());
        result.put("products", products);
        result.put("productCount", products.size());
        result.put("searchSuccess", !products.isEmpty());
        return result;
    }

    /**
     * Creates a batch success response for raw data searches (without weight extraction).
     *
     * @param allResults list of all ingredient search results
     * @return Map containing the complete batch response with statistics
     */
    private Map<String, Object> createBatchSuccessResponse(List<Map<String, Object>> allResults) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("totalIngredients", allResults.size());
        response.put("timestamp", System.currentTimeMillis());

        // Calculate summary statistics
        int totalProducts = allResults.stream()
                .mapToInt(result -> (Integer) result.get("productCount"))
                .sum();

        long successfulSearches = allResults.stream()
                .mapToLong(result -> (Boolean) result.get("searchSuccess") ? 1 : 0)
                .sum();

        response.put("totalProductsFound", totalProducts);
        response.put("successfulSearches", successfulSearches);
        response.put("failedSearches", allResults.size() - successfulSearches);

        response.put("ingredients", allResults);
        return response;
    }

    /**
     * Creates an enhanced batch success response with weight extraction statistics.
     *
     * <p>This method is used for filtered endpoint responses and includes detailed
     * statistics about weight extraction success rates and confidence levels.</p>
     *
     * @param allResults list of all ingredient search results
     * @return Map containing the complete batch response with weight statistics
     */
    private Map<String, Object> createBatchSuccessResponseWithWeights(List<Map<String, Object>> allResults) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("totalIngredients", allResults.size());
        response.put("timestamp", System.currentTimeMillis());

        // Calculate summary statistics
        int totalProducts = allResults.stream()
                .mapToInt(result -> (Integer) result.get("productCount"))
                .sum();

        long successfulSearches = allResults.stream()
                .mapToLong(result -> (Boolean) result.get("searchSuccess") ? 1 : 0)
                .sum();

        // Calculate weight extraction statistics
        int productsWithWeight = 0;
        int highConfidenceWeight = 0;

        for (Map<String, Object> ingredientResult : allResults) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> products = (List<Map<String, Object>>) ingredientResult.get("products");

            for (Map<String, Object> product : products) {
                @SuppressWarnings("unchecked")
                Map<String, Object> weight = (Map<String, Object>) product.get("weight");

                if (weight != null && weight.get("grams") != null) {
                    productsWithWeight++;
                    Integer confidence = (Integer) weight.get("confidence");
                    if (confidence != null && confidence >= 70) {
                        highConfidenceWeight++;
                    }
                }
            }
        }

        response.put("totalProductsFound", totalProducts);
        response.put("successfulSearches", successfulSearches);
        response.put("failedSearches", allResults.size() - successfulSearches);

        // Weight extraction statistics (only for filtered responses)
        Map<String, Object> weightStats = new HashMap<>();
        weightStats.put("totalProducts", totalProducts);
        weightStats.put("productsWithWeight", productsWithWeight);
        weightStats.put("highConfidenceExtractions", highConfidenceWeight);
        if (totalProducts > 0) {
            weightStats.put("extractionRate", Math.round((float) productsWithWeight / totalProducts * 100));
            weightStats.put("highConfidenceRate", Math.round((float) highConfidenceWeight / totalProducts * 100));
        } else {
            weightStats.put("extractionRate", 0);
            weightStats.put("highConfidenceRate", 0);
        }
        response.put("weightExtractionStats", weightStats);

        response.put("ingredients", allResults);
        return response;
    }

    /**
     * Builds the GraphQL request body for Tokopedia product search.
     *
     * <p>Creates a properly formatted GraphQL query with the specified product name
     * and all necessary parameters for Tokopedia's SearchProductV5Query operation.</p>
     *
     * @param productName the product name to search for
     * @return JSON string containing the complete GraphQL request
     */
    private String buildRequestBody(String productName) {
        String query = "query SearchProductV5Query($params: String!) { " +
                "searchProductV5(params: $params) { " +
                "header { " +
                "totalData " +
                "responseCode " +
                "keywordProcess " +
                "keywordIntention " +
                "componentID " +
                "isQuerySafe " +
                "additionalParams " +
                "backendFilters " +
                "meta { " +
                "dynamicFields " +
                "__typename " +
                "} " +
                "__typename " +
                "} " +
                "data { " +
                "totalDataText " +
                "products { " +
                "oldID: id " +
                "id: id_str_auto_ " +
                "ttsProductID " +
                "name " +
                "url " +
                "applink " +
                "mediaURL { " +
                "image " +
                "image300 " +
                "videoCustom " +
                "__typename " +
                "} " +
                "shop { " +
                "oldID: id " +
                "id: id_str_auto_ " +
                "ttsSellerID " +
                "name " +
                "url " +
                "city " +
                "tier " +
                "__typename " +
                "} " +
                "stock { " +
                "ttsSKUID " +
                "__typename " +
                "} " +
                "badge { " +
                "oldID: id " +
                "id: id_str_auto_ " +
                "title " +
                "url " +
                "__typename " +
                "} " +
                "price { " +
                "text " +
                "number " +
                "range " +
                "original " +
                "discountPercentage " +
                "__typename " +
                "} " +
                "freeShipping { " +
                "url " +
                "__typename " +
                "} " +
                "labelGroups { " +
                "position " +
                "title " +
                "type " +
                "url " +
                "styles { " +
                "key " +
                "value " +
                "__typename " +
                "} " +
                "__typename " +
                "} " +
                "labelGroupsVariant { " +
                "title " +
                "type " +
                "typeVariant " +
                "hexColor " +
                "__typename " +
                "} " +
                "category { " +
                "oldID: id " +
                "id: id_str_auto_ " +
                "name " +
                "breadcrumb " +
                "gaKey " +
                "__typename " +
                "} " +
                "rating " +
                "wishlist " +
                "ads { " +
                "id " +
                "productClickURL " +
                "productViewURL " +
                "productWishlistURL " +
                "tag " +
                "__typename " +
                "} " +
                "meta { " +
                "oldParentID: parentID " +
                "parentID: parentID_str_auto_ " +
                "oldWarehouseID: warehouseID " +
                "warehouseID: warehouseID_str_auto_ " +
                "isImageBlurred " +
                "isPortrait " +
                "__typename " +
                "} " +
                "__typename " +
                "} " +
                "__typename " +
                "} " +
                "__typename " +
                "} " +
                "}";

        String params = String.format(
                "device=desktop&enter_method=normal_search&l_name=sre&navsource=home%%2Chome&ob=23&page=1&q=%s&related=true&rows=1&safe_search=false&sc=&scheme=https&shipping=&show_adult=false&source=search&srp_component_id=02.01.00.00&srp_page_id=&srp_page_title=&st=product&start=0&topads_bucket=true&unique_id=6e3c4f0e9a244f5b6f7cf79f0b12b041&user_addressId=&user_cityId=176&user_districtId=2274&user_id=&user_lat=&user_long=&user_postCode=&user_warehouseId=&variants=&warehouses=",
                URLEncoder.encode(productName, StandardCharsets.UTF_8)
        );

        return String.format(
                "[{\"operationName\":\"SearchProductV5Query\",\"variables\":{\"params\":\"%s\"},\"query\":\"%s\"}]",
                params,
                query.replace("\"", "\\\"").replace("\n", "\\n")
        );
    }

    /**
     * Parses the raw GraphQL response from Tokopedia API.
     *
     * <p>Extracts product information from Tokopedia's GraphQL response format,
     * handling various response structures and error conditions. Returns only
     * the first product from the search results.</p>
     *
     * @param responseStr the raw JSON response string from Tokopedia
     * @return List of product data maps (typically containing 0 or 1 product)
     */
    private List<Map<String, Object>> parseResponse(String responseStr) {
        List<Map<String, Object>> products = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(responseStr);

            if (rootNode.isArray() && rootNode.size() > 0) {
                rootNode = rootNode.get(0);
            }

            JsonNode errors = rootNode.path("errors");
            if (!errors.isMissingNode() && errors.isArray() && errors.size() > 0) {
                return products;
            }

            JsonNode dataNode = rootNode.path("data");
            if (dataNode.isMissingNode()) {
                return products;
            }

            JsonNode searchResult = dataNode.path("searchProductV5");
            if (!searchResult.isMissingNode()) {
                JsonNode productsArray = searchResult.path("data").path("products");
                if (productsArray.isArray() && productsArray.size() > 0) {
                    Map<String, Object> product = objectMapper.convertValue(productsArray.get(0), Map.class);
                    products.add(product);
                }
            }

        } catch (Exception e) {
            // Silent error handling
        }

        return products;
    }

    /**
     * Filters and enhances product data with weight extraction.
     *
     * <p>Takes the full product data from Tokopedia and extracts only the relevant
     * fields, while adding weight information and price per gram calculations.
     * This method is the core of the value-added processing for the filtered endpoint.</p>
     *
     * @param fullProducts list of full product data maps from Tokopedia
     * @return list of filtered and enhanced product data maps
     */
    private List<Map<String, Object>> filterProductFields(List<Map<String, Object>> fullProducts) {
        List<Map<String, Object>> filteredProducts = new ArrayList<>();

        for (Map<String, Object> fullProduct : fullProducts) {
            Map<String, Object> filteredProduct = new HashMap<>();

            // Extract basic product information
            String productName = (String) fullProduct.get("name");
            filteredProduct.put("productName", productName);
            filteredProduct.put("productUrl", fullProduct.get("url"));

            // Extract Shop information
            Map<String, Object> shop = (Map<String, Object>) fullProduct.get("shop");
            if (shop != null) {
                filteredProduct.put("shopName", shop.get("name"));
                filteredProduct.put("shopUrl", shop.get("url"));
            } else {
                filteredProduct.put("shopName", null);
                filteredProduct.put("shopUrl", null);
            }

            // Extract Price information
            Map<String, Object> price = (Map<String, Object>) fullProduct.get("price");
            Integer priceNumber = null;
            if (price != null) {
                priceNumber = (Integer) price.get("number");
                filteredProduct.put("priceNumber", priceNumber);
            } else {
                filteredProduct.put("priceNumber", null);
            }

            // NEW: Extract weight information using WeightExtractor
            WeightExtractor.WeightInfo weightInfo = weightExtractor.extractWeight(productName);
            Map<String, Object> weightData = new HashMap<>();
            weightData.put("grams", weightInfo.getGrams());
            weightData.put("originalText", weightInfo.getOriginalText());
            weightData.put("unit", weightInfo.getUnit());
            weightData.put("confidence", weightInfo.getConfidence());

            // Calculate price per gram if both values available
            if (weightInfo.hasWeight() && priceNumber != null && priceNumber > 0) {
                int pricePerGram = Math.round((float) priceNumber / weightInfo.getGrams());
                weightData.put("pricePerGram", pricePerGram);
            } else {
                weightData.put("pricePerGram", null);
            }

            filteredProduct.put("weight", weightData);

            filteredProducts.add(filteredProduct);
        }

        return filteredProducts;
    }

    /**
     * Creates an error response map for failed requests.
     *
     * @param error the throwable that caused the error
     * @return Map containing error information and metadata
     */
    private Map<String, Object> createErrorResponse(Throwable error) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", error.getMessage());
        response.put("ingredients", Collections.emptyList());
        response.put("timestamp", System.currentTimeMillis());

        if (error instanceof WebClientResponseException) {
            WebClientResponseException webError = (WebClientResponseException) error;
            response.put("httpStatus", webError.getStatusCode().value());
            response.put("responseBody", webError.getResponseBodyAsString());
        }

        return response;
    }

    /**
     * Health check endpoint for monitoring application status.
     *
     * <p>Returns the current status of the application including the number
     * of available request slots in the semaphore for rate limiting monitoring.</p>
     *
     * @return ResponseEntity containing health status information
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("availableSlots", requestSemaphore.availablePermits());
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

    /**
     * Request class for ingredient search operations.
     *
     * <p>Represents a single ingredient search request containing both the
     * human-readable ingredient name and the corresponding search term
     * optimized for Tokopedia's search algorithm.</p>
     */
    public static class IngredientRequest {

        /** Human-readable name of the ingredient */
        private String ingredientName;

        /** Tokopedia-optimized search term for this ingredient */
        private String tokopediaName;

        /**
         * Gets the ingredient name.
         *
         * @return the human-readable ingredient name
         */
        public String getIngredientName() {
            return ingredientName;
        }

        /**
         * Sets the ingredient name.
         *
         * @param ingredientName the human-readable ingredient name to set
         */
        public void setIngredientName(String ingredientName) {
            this.ingredientName = ingredientName;
        }

        /**
         * Gets the Tokopedia search name.
         *
         * @return the Tokopedia-optimized search term
         */
        public String getTokopediaName() {
            return tokopediaName;
        }

        /**
         * Sets the Tokopedia search name.
         *
         * @param tokopediaName the Tokopedia-optimized search term to set
         */
        public void setTokopediaName(String tokopediaName) {
            this.tokopediaName = tokopediaName;
        }
    }

    /**
     * Legacy request class for backward compatibility.
     *
     * @deprecated Use {@link IngredientRequest} instead for new implementations
     */
    public static class ProductSearchRequest {

        /** The product name to search for */
        private String productName;

        /**
         * Gets the product name.
         *
         * @return the product name
         */
        public String getProductName() {
            return productName;
        }

        /**
         * Sets the product name.
         *
         * @param productName the product name to set
         */
        public void setProductName(String productName) {
            this.productName = productName;
        }
    }
}
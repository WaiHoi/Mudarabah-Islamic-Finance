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

@RestController
public class TokopediaController {

    private final WebClient webClient;
    private final TokopediaApiProperties apiProperties;
    private final ObjectMapper objectMapper;
    private final WeightExtractor weightExtractor;
    private final Semaphore requestSemaphore = new Semaphore(2);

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
     * Existing endpoint that returns filtered product fields WITH weight extraction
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
     * New endpoint that returns full product response from Tokopedia API (RAW DATA ONLY)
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

    private Map<String, Object> createIngredientResult(IngredientRequest ingredient, List<Map<String, Object>> products) {
        Map<String, Object> result = new HashMap<>();
        result.put("ingredientName", ingredient.getIngredientName());
        result.put("tokopediaName", ingredient.getTokopediaName());
        result.put("products", products);
        result.put("productCount", products.size());
        result.put("searchSuccess", !products.isEmpty());
        return result;
    }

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
     * Enhanced batch response with weight extraction statistics (for filtered endpoint only)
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
     * Enhanced filter method that includes weight extraction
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

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("availableSlots", requestSemaphore.availablePermits());
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

    // New request class for ingredient objects
    public static class IngredientRequest {
        private String ingredientName;
        private String tokopediaName;

        public String getIngredientName() {
            return ingredientName;
        }

        public void setIngredientName(String ingredientName) {
            this.ingredientName = ingredientName;
        }

        public String getTokopediaName() {
            return tokopediaName;
        }

        public void setTokopediaName(String tokopediaName) {
            this.tokopediaName = tokopediaName;
        }
    }

    // Keep the old ProductSearchRequest for backward compatibility if needed
    public static class ProductSearchRequest {
        private String productName;

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }
    }
}
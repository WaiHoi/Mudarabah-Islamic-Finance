package net.lab;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.*;

@RestController
public class TokopediaController {

    private final WebClient webClient;
    private final TokopediaApiProperties apiProperties;
    private final ObjectMapper objectMapper;

    public TokopediaController(@Qualifier("tokopediaWebClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/tokopedia/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Object>> searchProducts(@RequestBody ProductSearchRequest request) {
        System.out.println("=== TOKOPEDIA SEARCH: " + request.getProductName() + " ===");

        return performSearch(request)
                .onErrorResume(error -> {
                    System.err.println("❌ TOKOPEDIA ERROR for " + request.getProductName() + ": " + error.getMessage());

                    if (error instanceof WebClientResponseException) {
                        WebClientResponseException webError = (WebClientResponseException) error;
                        System.err.println("Status Code: " + webError.getStatusCode());
                        System.err.println("Response Body: " + webError.getResponseBodyAsString());
                    }

                    Map<String, Object> errorResponse = createErrorResponse(error, request.getProductName());
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body((Object) errorResponse));
                });
    }

    private Mono<ResponseEntity<Object>> performSearch(ProductSearchRequest request) {
        String requestBody = buildRequestBody(request.getProductName());

        System.out.println("=== REQUEST DETAILS ===");
        System.out.println("URL: " + apiProperties.getBaseUrl() + "/graphql/SearchProductV5Query");
        System.out.println("Request Body: " + requestBody);
        System.out.println("========================");

        return webClient.post()
                .uri("/graphql/SearchProductV5Query")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "*/*")
                .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Cache-Control", "no-cache")
                .header("Pragma", "no-cache")
                .header("Referer", "https://www.tokopedia.com/search?st=product&q=" + request.getProductName().replace(" ", "%20"))
                .header("Origin", "https://www.tokopedia.com")
                .header("Sec-Fetch-Dest", "empty")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-Fetch-Site", "same-site")
                .header("X-Source", "tokopedia-lite")
                .header("X-Device", "desktop")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(15))
                .retryWhen(Retry.backoff(1, Duration.ofSeconds(2)))
                .map(responseStr -> {
                    System.out.println("✅ TOKOPEDIA SUCCESS for " + request.getProductName());
                    System.out.println("Response preview: " + responseStr.substring(0, Math.min(300, responseStr.length())) + "...");

                    try {
                        // Parse the raw response and filter it
                        JsonNode rawResponse = objectMapper.readTree(responseStr);
                        Object filteredResponse = filterTokopediaResponse(rawResponse, request.getProductName());

                        return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(filteredResponse);
                    } catch (Exception e) {
                        System.err.println("Failed to parse/filter response: " + e.getMessage());
                        Map<String, Object> errorResponse = createErrorResponse(e, request.getProductName());
                        return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_JSON)
                                .body((Object) errorResponse);
                    }
                });
    }

    private Object filterTokopediaResponse(JsonNode rawResponse, String searchTerm) {
        try {
            // Navigate to the products array
            JsonNode searchData = rawResponse.get(0).get("data").get("searchProductV5").get("data");
            JsonNode productsArray = searchData.get("products");

            if (productsArray == null || !productsArray.isArray()) {
                return createNoProductsResponse(searchTerm);
            }

            // Create filtered response structure
            ObjectNode filteredResponse = objectMapper.createObjectNode();
            filteredResponse.put("success", true);
            filteredResponse.put("searchTerm", searchTerm);
            filteredResponse.put("totalProducts", productsArray.size());
            filteredResponse.put("timestamp", System.currentTimeMillis());

            // Create filtered products array
            ArrayNode filteredProducts = objectMapper.createArrayNode();

            for (JsonNode product : productsArray) {
                ObjectNode filteredProduct = objectMapper.createObjectNode();

                // Basic product info
                filteredProduct.put("id", product.get("id").asText());
                filteredProduct.put("name", product.get("name").asText());

                // Price information
                ObjectNode priceInfo = objectMapper.createObjectNode();
                JsonNode price = product.get("price");
                priceInfo.put("text", price.get("text").asText());
                priceInfo.put("number", price.get("number").asLong());
                priceInfo.put("original", price.has("original") && !price.get("original").asText().isEmpty()
                        ? price.get("original").asText() : null);
                priceInfo.put("discountPercentage", price.get("discountPercentage").asInt());
                filteredProduct.set("price", priceInfo);

                // Shop information
                ObjectNode shopInfo = objectMapper.createObjectNode();
                JsonNode shop = product.get("shop");
                shopInfo.put("name", shop.get("name").asText());
                shopInfo.put("city", shop.get("city").asText());
                filteredProduct.set("shop", shopInfo);

                // Rating
                JsonNode rating = product.get("rating");
                filteredProduct.put("rating", rating != null && !rating.asText().isEmpty()
                        ? rating.asText() : "No rating");

                // Image (main image only)
                filteredProduct.put("image", product.get("mediaURL").get("image").asText());

                // Category (name only)
                filteredProduct.put("category", product.get("category").get("name").asText());

                filteredProducts.add(filteredProduct);
            }

            filteredResponse.set("products", filteredProducts);

            // Add summary statistics
            addSummaryStatistics(filteredResponse, filteredProducts);

            return filteredResponse;

        } catch (Exception e) {
            System.err.println("Error filtering response: " + e.getMessage());
            return createErrorResponse(e, searchTerm);
        }
    }

    private void addSummaryStatistics(ObjectNode response, ArrayNode products) {
        ObjectNode summary = objectMapper.createObjectNode();

        // Category breakdown
        Map<String, Integer> categoryCount = new HashMap<>();

        // Price analysis
        List<Long> prices = new ArrayList<>();
        int ratedProductsCount = 0;
        double totalRating = 0.0;

        // City analysis
        Map<String, Integer> cityCount = new HashMap<>();

        for (JsonNode product : products) {
            // Categories
            String category = product.get("category").asText();
            categoryCount.put(category, categoryCount.getOrDefault(category, 0) + 1);

            // Prices
            long price = product.get("price").get("number").asLong();
            if (price > 0) {
                prices.add(price);
            }

            // Ratings
            String rating = product.get("rating").asText();
            if (!rating.equals("No rating") && !rating.isEmpty()) {
                try {
                    totalRating += Double.parseDouble(rating);
                    ratedProductsCount++;
                } catch (NumberFormatException ignored) {}
            }

            // Cities
            String city = product.get("shop").get("city").asText();
            cityCount.put(city, cityCount.getOrDefault(city, 0) + 1);
        }

        // Add category summary
        ObjectNode categorySummary = objectMapper.createObjectNode();
        categoryCount.forEach(categorySummary::put);
        summary.set("categoriesCount", categorySummary);

        // Add price summary
        if (!prices.isEmpty()) {
            ObjectNode priceSummary = objectMapper.createObjectNode();
            priceSummary.put("minimum", Collections.min(prices));
            priceSummary.put("maximum", Collections.max(prices));
            priceSummary.put("average", prices.stream().mapToLong(Long::longValue).sum() / prices.size());
            summary.set("priceAnalysis", priceSummary);
        }

        // Add rating summary
        if (ratedProductsCount > 0) {
            ObjectNode ratingSummary = objectMapper.createObjectNode();
            ratingSummary.put("productsWithRatings", ratedProductsCount);
            ratingSummary.put("totalProducts", products.size());
            ratingSummary.put("averageRating", Math.round(totalRating / ratedProductsCount * 10.0) / 10.0);
            summary.set("ratingAnalysis", ratingSummary);
        }

        // Add top cities
        List<Map.Entry<String, Integer>> topCities = cityCount.entrySet()
                .stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .toList();

        ObjectNode cityTopList = objectMapper.createObjectNode();
        topCities.forEach(entry -> cityTopList.put(entry.getKey(), entry.getValue()));
        summary.set("topCities", cityTopList);

        response.set("summary", summary);
    }

    private Map<String, Object> createNoProductsResponse(String searchTerm) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("searchTerm", searchTerm);
        response.put("totalProducts", 0);
        response.put("products", new ArrayList<>());
        response.put("message", "No products found for search term: " + searchTerm);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private String buildRequestBody(String productName) {
        String query = apiProperties.getGraphql().getQuery().replace("\n", "\\n").replace("\"", "\\\"");
        String params = apiProperties.getGraphql().getParamsTemplate().replace("${productName}", productName);

        return String.format(
                "[{\"operationName\":\"%s\",\"variables\":{\"params\":\"%s\"},\"query\":\"%s\"}]",
                apiProperties.getGraphql().getOperationName(),
                params,
                query
        );
    }

    private Map<String, Object> createErrorResponse(Throwable error, String searchTerm) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("searchTerm", searchTerm);
        response.put("error", error.getMessage());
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
        health.put("baseUrl", apiProperties.getBaseUrl());
        health.put("graphqlEndpoint", apiProperties.getBaseUrl() + "/graphql/SearchProductV5Query");
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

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
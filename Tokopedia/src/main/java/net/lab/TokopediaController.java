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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
        System.out.println("=== MINIMAL TOKOPEDIA SEARCH: " + request.getProductName() + " ===");
        return performMinimalSearch(request);
    }

    private Mono<ResponseEntity<Object>> performMinimalSearch(ProductSearchRequest request) {
        String requestBody = buildMinimalRequestBody(request.getProductName());

        System.out.println("=== MINIMAL REQUEST ===");
        System.out.println("URL: " + apiProperties.getBaseUrl() + "/graphql/SearchProductV5Query");
        System.out.println("Only headers: Content-Type and User-Agent");
        System.out.println("Request Body: " + requestBody);
        System.out.println("=======================");

        return webClient.post()
                .uri("/graphql/SearchProductV5Query")
                .contentType(MediaType.APPLICATION_JSON)

                // ONLY THESE TWO HEADERS
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36")
                // Content-Type is already set by .contentType() above

                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(30))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(3)))
                .map(responseStr -> {
                    System.out.println("✅ MINIMAL SUCCESS for " + request.getProductName());
                    System.out.println("Response length: " + responseStr.length());
                    System.out.println("Response preview: " + responseStr.substring(0, Math.min(200, responseStr.length())));

                    try {
                        JsonNode rawResponse = objectMapper.readTree(responseStr);

                        // Check for GraphQL errors first
                        if (rawResponse.isArray() && rawResponse.size() > 0) {
                            JsonNode firstResponse = rawResponse.get(0);
                            if (firstResponse.has("errors")) {
                                System.err.println("❌ GraphQL Errors: " + firstResponse.get("errors"));
                                Object errorResult = Map.of(
                                        "success", false,
                                        "error", "GraphQL errors",
                                        "details", firstResponse.get("errors"),
                                        "searchTerm", request.getProductName()
                                );
                                return ResponseEntity.ok(errorResult);
                            }
                        }

                        Object filteredResponse = filterTokopediaResponse(rawResponse, request.getProductName());
                        return ResponseEntity.ok(filteredResponse);

                    } catch (Exception e) {
                        System.err.println("Failed to parse response: " + e.getMessage());
                        Object errorResponse = createErrorResponse(e, request.getProductName());
                        return ResponseEntity.ok(errorResponse);
                    }
                })
                .onErrorResume(error -> {
                    System.err.println("❌ REQUEST FAILED: " + error.getMessage());

                    if (error instanceof WebClientResponseException) {
                        WebClientResponseException webError = (WebClientResponseException) error;
                        System.err.println("Status: " + webError.getStatusCode());
                        System.err.println("Response: " + webError.getResponseBodyAsString());
                    }

                    Object errorResponse = createErrorResponse(error, request.getProductName());
                    // FIXED: Explicitly cast to ResponseEntity<Object>
                    return Mono.just((ResponseEntity<Object>) ResponseEntity.ok(errorResponse));
                });
    }

    private String buildMinimalRequestBody(String productName) {
        try {
            // Use the simple params from your application.properties
            String simpleParams = apiProperties.getGraphql().getParamsTemplate()
                    .replace("${productName}", URLEncoder.encode(productName, StandardCharsets.UTF_8));

            // Use the simple query from your application.properties
            String simpleQuery = apiProperties.getGraphql().getQuery();

            // Create clean request body
            Map<String, Object> requestMap = new HashMap<>();
            requestMap.put("operationName", apiProperties.getGraphql().getOperationName());
            requestMap.put("variables", Map.of("params", simpleParams));
            requestMap.put("query", simpleQuery);

            // Convert to JSON array format that Tokopedia expects
            String requestBody = "[" + objectMapper.writeValueAsString(requestMap) + "]";

            System.out.println("📝 Simple params: " + simpleParams);
            System.out.println("📝 Request body length: " + requestBody.length());

            return requestBody;

        } catch (Exception e) {
            System.err.println("Error building minimal request body: " + e.getMessage());
            throw new RuntimeException("Failed to build request body", e);
        }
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
                if (product.has("price")) {
                    ObjectNode priceInfo = objectMapper.createObjectNode();
                    JsonNode price = product.get("price");
                    priceInfo.put("text", price.has("text") ? price.get("text").asText() : "N/A");
                    priceInfo.put("number", price.has("number") ? price.get("number").asLong() : 0);
                    filteredProduct.set("price", priceInfo);
                }

                // Shop information
                if (product.has("shop")) {
                    ObjectNode shopInfo = objectMapper.createObjectNode();
                    JsonNode shop = product.get("shop");
                    shopInfo.put("name", shop.has("name") ? shop.get("name").asText() : "N/A");
                    shopInfo.put("city", shop.has("city") ? shop.get("city").asText() : "N/A");
                    filteredProduct.set("shop", shopInfo);
                }

                // Rating
                filteredProduct.put("rating", product.has("rating") ? product.get("rating").asText() : "No rating");

                // Image
                if (product.has("mediaURL") && product.get("mediaURL").has("image")) {
                    filteredProduct.put("image", product.get("mediaURL").get("image").asText());
                }

                filteredProducts.add(filteredProduct);
            }

            filteredResponse.set("products", filteredProducts);
            return filteredResponse;

        } catch (Exception e) {
            System.err.println("Error filtering response: " + e.getMessage());
            return createErrorResponse(e, searchTerm);
        }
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

    // Test endpoint to see what request body will be sent
    @PostMapping("/tokopedia/debug-request")
    public ResponseEntity<Map<String, Object>> debugRequest(@RequestBody ProductSearchRequest request) {
        try {
            String requestBody = buildMinimalRequestBody(request.getProductName());

            Map<String, Object> debug = new HashMap<>();
            debug.put("searchTerm", request.getProductName());
            debug.put("requestBody", requestBody);
            debug.put("requestBodyLength", requestBody.length());
            debug.put("headers", Map.of(
                    "Content-Type", "application/json",
                    "User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
            ));
            debug.put("url", apiProperties.getBaseUrl() + "/graphql/SearchProductV5Query");

            return ResponseEntity.ok(debug);

        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                    "error", e.getMessage(),
                    "searchTerm", request.getProductName()
            ));
        }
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
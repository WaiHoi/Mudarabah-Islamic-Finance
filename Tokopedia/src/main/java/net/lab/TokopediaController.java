package net.lab;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.concurrent.Semaphore;

@RestController
public class TokopediaController {

    private final WebClient webClient;
    private final TokopediaApiProperties apiProperties;
    private final ObjectMapper objectMapper;
    private final Semaphore requestSemaphore = new Semaphore(2);

    // Use @Qualifier to specify which WebClient bean to inject
    public TokopediaController(@Qualifier("tokopediaWebClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/tokopedia/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> searchProducts(@RequestBody ProductSearchRequest request) {
        System.out.println("=== TOKOPEDIA WEB SCRAPER: Processing " + request.getProductName() + " ===");

        return Mono.fromCallable(() -> {
                    try {
                        requestSemaphore.acquire();
                        System.out.println("🔒 ACQUIRED slot for: " + request.getProductName());
                        return request;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Request interrupted", e);
                    }
                })
                .flatMap(req -> performSearch(req))
                .doFinally(signalType -> {
                    requestSemaphore.release();
                    System.out.println("🔓 RELEASED slot for: " + request.getProductName());
                })
                .onErrorResume(error -> {
                    System.err.println("❌ TOKOPEDIA SCRAPER ERROR for " + request.getProductName() + ": " + error.getMessage());

                    if (error instanceof WebClientResponseException) {
                        WebClientResponseException webError = (WebClientResponseException) error;
                        System.err.println("Status Code: " + webError.getStatusCode());
                        System.err.println("Response Body: " + webError.getResponseBodyAsString());
                    }

                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    private Mono<ResponseEntity<Map<String, Object>>> performSearch(ProductSearchRequest request) {
        // FIXED: Use the correct request body format based on real Tokopedia API
        String requestBody = buildCorrectRequestBody(request.getProductName());

        System.out.println("=== TOKOPEDIA SCRAPER REQUEST DETAILS ===");
        System.out.println("URL: " + apiProperties.getBaseUrl() + "/graphql");
        System.out.println("Request Body: " + requestBody);
        System.out.println("==========================================");

        return webClient.post()
                .uri("/graphql")  // FIXED: Correct endpoint path
                .contentType(MediaType.APPLICATION_JSON)

                // FIXED: Add all required headers based on real browser requests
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
                    System.out.println("✅ TOKOPEDIA SCRAPER SUCCESS for " + request.getProductName());
                    System.out.println("Response preview: " + responseStr.substring(0, Math.min(300, responseStr.length())) + "...");

                    List<Map<String, Object>> products = parseFixedResponse(responseStr);
                    Map<String, Object> jsonResponse = createSuccessResponse(products, request.getProductName());

                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(jsonResponse);
                });
    }

    // FIXED: Try multiple different GraphQL queries that might work
    private String buildCorrectRequestBody(String productName) {
        // Option 1: Try the full SearchProductV5Query from your original config
        String fullQuery = apiProperties.getGraphql().getQuery().replace("\n", "\\n").replace("\"", "\\\"");
        String fullParams = apiProperties.getGraphql().getParamsTemplate().replace("${productName}", productName);

        String option1 = String.format(
                "[{\"operationName\":\"%s\",\"variables\":{\"params\":\"%s\"},\"query\":\"%s\"}]",
                apiProperties.getGraphql().getOperationName(),
                fullParams,
                fullQuery
        );

        System.out.println("=== TRYING ORIGINAL FULL QUERY ===");
        return option1;
    }

    // Alternative simplified request for testing
    @PostMapping(value = "/search/tokopedia/simple", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> searchProductsSimple(@RequestBody ProductSearchRequest request) {
        String simpleRequestBody = buildSimpleTestRequest(request.getProductName());

        System.out.println("=== SIMPLE TOKOPEDIA SCRAPER TEST ===");
        System.out.println("Body: " + simpleRequestBody);

        return webClient.post()
                .uri("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "*/*")
                .header("Referer", "https://www.tokopedia.com")
                .header("Origin", "https://www.tokopedia.com")
                .bodyValue(simpleRequestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .map(responseStr -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("rawResponse", responseStr);
                    result.put("responseLength", responseStr.length());
                    result.put("mode", "scraper_simple");
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(error -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("error", error.getMessage());
                    result.put("mode", "scraper_simple_error");
                    if (error instanceof WebClientResponseException) {
                        WebClientResponseException webError = (WebClientResponseException) error;
                        result.put("statusCode", webError.getStatusCode().value());
                        result.put("responseBody", webError.getResponseBodyAsString());
                    }
                    return Mono.just(ResponseEntity.ok(result));
                });
    }

    private String buildSimpleTestRequest(String productName) {
        // Very simple test query to see what the API expects
        return String.format(
                "[{\"operationName\":\"test\",\"variables\":{\"query\":\"%s\"},\"query\":\"query test($query: String) { __typename }\"}]",
                productName
        );
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("mode", "web_scraper");
        health.put("availableSlots", requestSemaphore.availablePermits());
        health.put("baseUrl", apiProperties.getBaseUrl());
        health.put("graphqlEndpoint", apiProperties.getBaseUrl() + "/graphql");
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

    // Test the basic connection and headers
    @GetMapping("/test-graphql-endpoint")
    public Mono<ResponseEntity<Map<String, Object>>> testGraphQLEndpoint() {
        String testQuery = "[{\"operationName\":null,\"variables\":{},\"query\":\"{__schema {types {name}}}\"}]";

        return webClient.post()
                .uri("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "*/*")
                .header("Referer", "https://www.tokopedia.com")
                .bodyValue(testQuery)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .map(response -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "Tokopedia GraphQL endpoint is accessible");
                    result.put("responsePreview", response.substring(0, Math.min(200, response.length())));
                    result.put("mode", "web_scraper_test");
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(error -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("error", error.getMessage());
                    result.put("mode", "web_scraper_test_error");
                    if (error instanceof WebClientResponseException) {
                        WebClientResponseException webError = (WebClientResponseException) error;
                        result.put("statusCode", webError.getStatusCode().value());
                        result.put("responseBody", webError.getResponseBodyAsString());
                    }
                    return Mono.just(ResponseEntity.ok(result));
                });
    }

    private List<Map<String, Object>> parseFixedResponse(String responseStr) {
        List<Map<String, Object>> products = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(responseStr);

            // Handle array response
            if (rootNode.isArray() && rootNode.size() > 0) {
                rootNode = rootNode.get(0);
            }

            // Check for errors first
            JsonNode errors = rootNode.path("errors");
            if (!errors.isMissingNode() && errors.isArray() && errors.size() > 0) {
                System.err.println("GraphQL errors found:");
                for (JsonNode error : errors) {
                    System.err.println("- " + error.path("message").asText());
                }
                return products; // Return empty list if there are errors
            }

            // Try to navigate to products - the path might be different
            JsonNode dataNode = rootNode.path("data");
            if (dataNode.isMissingNode()) {
                System.out.println("No 'data' field found in response");
                return products;
            }

            // Look for SearchProductV5 or similar
            JsonNode searchResult = dataNode.path("searchProductV5");
            if (!searchResult.isMissingNode()) {
                JsonNode productsArray = searchResult.path("data").path("products");
                if (productsArray.isArray()) {
                    System.out.println("Found products array with " + productsArray.size() + " items");
                    for (int i = 0; i < Math.min(productsArray.size(), 10); i++) {
                        Map<String, Object> product = extractProductInfo(productsArray.get(i));
                        if (product != null) {
                            products.add(product);
                        }
                    }
                }
            } else {
                System.out.println("SearchProductV5 not found, available fields: " + dataNode.fieldNames());
            }

        } catch (Exception e) {
            System.err.println("Error parsing response: " + e.getMessage());
            e.printStackTrace();
        }

        return products;
    }

    private Map<String, Object> extractProductInfo(JsonNode product) {
        try {
            Map<String, Object> productInfo = new HashMap<>();

            productInfo.put("id", product.path("id").asText(""));
            productInfo.put("name", product.path("name").asText(""));
            productInfo.put("url", product.path("url").asText(""));
            productInfo.put("imageUrl", product.path("imageUrl").asText(""));

            // Price handling
            JsonNode priceNode = product.path("price");
            if (priceNode.isTextual()) {
                productInfo.put("price", priceNode.asText());
            } else if (priceNode.isObject()) {
                productInfo.put("price", priceNode.path("text").asText(""));
            } else {
                productInfo.put("price", "Price not available");
            }

            productInfo.put("rating", product.path("rating").asDouble(0.0));
            productInfo.put("reviewCount", product.path("countReview").asInt(0));

            // Shop info
            JsonNode shop = product.path("shop");
            Map<String, Object> shopInfo = new HashMap<>();
            shopInfo.put("name", shop.path("name").asText("Unknown"));
            shopInfo.put("city", shop.path("city").asText("Unknown"));
            productInfo.put("shop", shopInfo);

            return productInfo.get("name").toString().trim().isEmpty() ? null : productInfo;

        } catch (Exception e) {
            System.err.println("Error extracting product: " + e.getMessage());
            return null;
        }
    }

    private Map<String, Object> createSuccessResponse(List<Map<String, Object>> products, String searchTerm) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("searchTerm", searchTerm);
        response.put("totalProducts", products.size());
        response.put("timestamp", System.currentTimeMillis());
        response.put("products", products);
        response.put("mode", "web_scraper");
        return response;
    }

    private Map<String, Object> createErrorResponse(Throwable error) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", error.getMessage());
        response.put("products", Collections.emptyList());
        response.put("timestamp", System.currentTimeMillis());
        response.put("mode", "web_scraper_error");

        if (error instanceof WebClientResponseException) {
            WebClientResponseException webError = (WebClientResponseException) error;
            response.put("httpStatus", webError.getStatusCode().value());
            response.put("responseBody", webError.getResponseBodyAsString());
        }

        return response;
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
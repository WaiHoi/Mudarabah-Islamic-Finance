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

    private static final String DEVICE_ID = "6503128158113710458";
    private static final String UNIQUE_ID = "6e3c4f0e9a244f5b6f7cf79f0b12b041";
    private static final String JAKARTA_CITY_ID = "176";  // From the cURL - this is Jakarta's ID
    private static final String JAKARTA_DISTRICT_ID = "2274"; // From the cURL

    public TokopediaController(@Qualifier("tokopediaWebClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/tokopedia/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Object>> searchProducts(@RequestBody ProductSearchRequest request) {
        System.out.println("=== TOKOPEDIA EXACT SEARCH: " + request.getProductName() + " ===");
        return performExactSearch(request);
    }

    private Mono<ResponseEntity<Object>> performExactSearch(ProductSearchRequest request) {
        String requestBody = buildExactRequestBody(request.getProductName());

        System.out.println("=== EXACT TOKOPEDIA REQUEST ===");
        System.out.println("URL: https://gql.tokopedia.com/graphql/SearchProductV5Query");
        System.out.println("Using Jakarta City ID: " + JAKARTA_CITY_ID);
        System.out.println("Using Jakarta District ID: " + JAKARTA_DISTRICT_ID);
        System.out.println("Request Body Length: " + requestBody.length());
        System.out.println("================================");

        return webClient.post()
                .uri("/graphql/SearchProductV5Query")
                .contentType(MediaType.APPLICATION_JSON)

                // EXACT HEADERS FROM THE CURL REQUEST
                .header("sec-ch-ua-platform", "\"Windows\"")
                .header("sec-ch-ua", "\"Not)A;Brand\";v=\"8\", \"Chromium\";v=\"138\", \"Brave\";v=\"138\"")
                .header("x-price-center", "true")
                .header("iris_session_id", "") // Empty as in original
                .header("bd-device-id", DEVICE_ID)
                .header("sec-ch-ua-mobile", "?0")
                .header("accept", "*/*")
                .header("content-type", "application/json")
                .header("bd-web-id", DEVICE_ID)
                .header("Referer", "https://www.tokopedia.com/")
                .header("x-source", "tokopedia-lite")
                .header("x-dark-mode", "false")
                .header("tkpd-userid", "") // Empty as in original
                .header("x-device", "desktop-0.0")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36")
                .header("x-tkpd-lite-service", "zeus")

                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(20))
                .retryWhen(Retry.backoff(1, Duration.ofSeconds(2)))
                .map(responseStr -> {
                    System.out.println("✅ EXACT TOKOPEDIA SUCCESS for " + request.getProductName());
                    System.out.println("Response length: " + responseStr.length());

                    try {
                        JsonNode rawResponse = objectMapper.readTree(responseStr);
                        Object filteredResponse = filterTokopediaResponse(rawResponse, request.getProductName());

                        return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(filteredResponse);
                    } catch (Exception e) {
                        System.err.println("Failed to parse response: " + e.getMessage());
                        e.printStackTrace();
                        Map<String, Object> errorResponse = createErrorResponse(e, request.getProductName());
                        return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_JSON)
                                .body((Object) errorResponse);
                    }
                });
    }

    private String buildExactRequestBody(String productName) {
        try {
            // EXACT parameters from the cURL request
            String exactParams = String.format(
                    "device=desktop&enter_method=normal_search&l_name=sre&navsource=home&ob=23&page=1" +
                            "&q=%s&related=true&rows=60&safe_search=false&sc=&scheme=https&shipping=" +
                            "&show_adult=false&source=universe&srp_component_id=01.02.01.01&srp_keyword_position=0" +
                            "&srp_keyword_suggestion_method=history_sug&st=product&start=0&topads_bucket=true" +
                            "&unique_id=%s&user_addressId=&user_cityId=%s&user_districtId=%s&user_id=" +
                            "&user_lat=&user_long=&user_postCode=&user_warehouseId=&variants=&warehouses=",
                    URLEncoder.encode(productName, StandardCharsets.UTF_8),
                    UNIQUE_ID,
                    JAKARTA_CITY_ID,
                    JAKARTA_DISTRICT_ID
            );

            // EXACT GraphQL query from the cURL
            String exactQuery = "query SearchProductV5Query($params: String!) {\\n  searchProductV5(params: $params) {\\n    header {\\n      totalData\\n      responseCode\\n      keywordProcess\\n      keywordIntention\\n      componentID\\n      isQuerySafe\\n      additionalParams\\n      backendFilters\\n      meta {\\n        dynamicFields\\n        __typename\\n      }\\n      __typename\\n    }\\n    data {\\n      totalDataText\\n      banner {\\n        position\\n        text\\n        applink\\n        url\\n        imageURL\\n        componentID\\n        trackingOption\\n        __typename\\n      }\\n      redirection {\\n        url\\n        __typename\\n      }\\n      related {\\n        relatedKeyword\\n        position\\n        trackingOption\\n        otherRelated {\\n          keyword\\n          url\\n          applink\\n          componentID\\n          products {\\n            oldID: id\\n            id: id_str_auto_\\n            name\\n            url\\n            applink\\n            mediaURL {\\n              image\\n              __typename\\n            }\\n            shop {\\n              oldID: id\\n              id: id_str_auto_\\n              name\\n              city\\n              tier\\n              __typename\\n            }\\n            badge {\\n              oldID: id\\n              id: id_str_auto_\\n              title\\n              url\\n              __typename\\n            }\\n            price {\\n              text\\n              number\\n              __typename\\n            }\\n            freeShipping {\\n              url\\n              __typename\\n            }\\n            labelGroups {\\n              position\\n              title\\n              type\\n              url\\n              styles {\\n                key\\n                value\\n                __typename\\n              }\\n              __typename\\n            }\\n            rating\\n            wishlist\\n            ads {\\n              id\\n              productClickURL\\n              productViewURL\\n              productWishlistURL\\n              tag\\n              __typename\\n            }\\n            meta {\\n              oldWarehouseID: warehouseID\\n              warehouseID: warehouseID_str_auto_\\n              componentID\\n              __typename\\n            }\\n            __typename\\n          }\\n          __typename\\n        }\\n        __typename\\n      }\\n      suggestion {\\n        currentKeyword\\n        suggestion\\n        query\\n        text\\n        componentID\\n        trackingOption\\n        __typename\\n      }\\n      ticker {\\n        oldID: id\\n        id: id_str_auto_\\n        text\\n        query\\n        applink\\n        componentID\\n        trackingOption\\n        __typename\\n      }\\n      violation {\\n        headerText\\n        descriptionText\\n        imageURL\\n        ctaURL\\n        ctaApplink\\n        buttonText\\n        buttonType\\n        __typename\\n      }\\n      products {\\n        oldID: id\\n        id: id_str_auto_\\n        ttsProductID\\n        name\\n        url\\n        applink\\n        mediaURL {\\n          image\\n          image300\\n          videoCustom\\n          __typename\\n        }\\n        shop {\\n          oldID: id\\n          id: id_str_auto_\\n          ttsSellerID\\n          name\\n          url\\n          city\\n          tier\\n          __typename\\n        }\\n        stock {\\n          ttsSKUID\\n          __typename\\n        }\\n        badge {\\n          oldID: id\\n          id: id_str_auto_\\n          title\\n          url\\n          __typename\\n        }\\n        price {\\n          text\\n          number\\n          range\\n          original\\n          discountPercentage\\n          __typename\\n        }\\n        freeShipping {\\n          url\\n          __typename\\n        }\\n        labelGroups {\\n          position\\n          title\\n          type\\n          url\\n          styles {\\n            key\\n            value\\n            __typename\\n          }\\n          __typename\\n        }\\n        labelGroupsVariant {\\n          title\\n          type\\n          typeVariant\\n          hexColor\\n          __typename\\n        }\\n        category {\\n          oldID: id\\n          id: id_str_auto_\\n          name\\n          breadcrumb\\n          gaKey\\n          __typename\\n        }\\n        rating\\n        wishlist\\n        ads {\\n          id\\n          productClickURL\\n          productViewURL\\n          productWishlistURL\\n          tag\\n          __typename\\n        }\\n        meta {\\n          oldParentID: parentID\\n          parentID: parentID_str_auto_\\n          oldWarehouseID: warehouseID\\n          warehouseID: warehouseID_str_auto_\\n          isImageBlurred\\n          isPortrait\\n          __typename\\n        }\\n        __typename\\n      }\\n      __typename\\n    }\\n    __typename\\n  }\\n}\\n";

            String requestBody = String.format(
                    "[{\"operationName\":\"SearchProductV5Query\",\"variables\":{\"params\":\"%s\"},\"query\":\"%s\"}]",
                    exactParams,
                    exactQuery
            );

            System.out.println("🔍 EXACT PARAMS: " + exactParams);
            return requestBody;

        } catch (Exception e) {
            System.err.println("Error building exact request body: " + e.getMessage());
            e.printStackTrace();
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
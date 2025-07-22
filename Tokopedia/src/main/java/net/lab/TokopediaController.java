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
    private final Semaphore requestSemaphore = new Semaphore(2);

    public TokopediaController(@Qualifier("webClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/search/tokopedia", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> searchProducts(@RequestBody ProductSearchRequest request) {
        return Mono.fromCallable(() -> {
                    try {
                        requestSemaphore.acquire();
                        return request;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Request interrupted", e);
                    }
                })
                .flatMap(req -> performSearch(req))
                .doFinally(signalType -> requestSemaphore.release())
                .onErrorResume(error -> {
                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    private Mono<ResponseEntity<Map<String, Object>>> performSearch(ProductSearchRequest request) {
        String requestBody = buildRequestBody(request.getProductName());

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
                    List<Map<String, Object>> products = parseResponse(responseStr);
                    Map<String, Object> jsonResponse = createSuccessResponse(products, request.getProductName());

                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(jsonResponse);
                });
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

    private Map<String, Object> createSuccessResponse(List<Map<String, Object>> products, String searchTerm) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("searchTerm", searchTerm);
        response.put("totalProducts", products.size());
        response.put("timestamp", System.currentTimeMillis());
        response.put("products", products);
        return response;
    }

    private Map<String, Object> createErrorResponse(Throwable error) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", error.getMessage());
        response.put("products", Collections.emptyList());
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
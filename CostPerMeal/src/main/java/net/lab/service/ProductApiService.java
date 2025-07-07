package net.lab.service;

import net.lab.products.dto.Product;
import net.lab.products.dto.ProductApiResponse;
import net.lab.products.dto.ProductQuantity;
import net.lab.products.dto.ProductSearchRequest;
import net.lab.products.dto.*;
import net.lab.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for interacting with the product API to search and process product information.
 * Handles product search, quantity parsing, and best value selection.
 */
@Service
public class ProductApiService {

    private static final Logger logger = LoggerFactory.getLogger(ProductApiService.class);

    private final WebClient webClient;
    private final QuantityParsingService quantityParsingService;
    private final FlowControlService flowControlService; // ADD THIS

    @Value("${products.api.url}")
    private String productsApiBaseUrl;

    // UPDATE CONSTRUCTOR
    public ProductApiService(WebClient.Builder webClientBuilder,
                             QuantityParsingService quantityParsingService,
                             FlowControlService flowControlService) { // ADD THIS PARAMETER
        this.webClient = webClientBuilder.build();
        this.quantityParsingService = quantityParsingService;
        this.flowControlService = flowControlService; // ADD THIS LINE
    }



    /**
     * Search for products by ingredient name and enrich with quantity information.
     *
     * @param ingredientName the name of the ingredient to search for
     * @return Mono containing list of enriched products
     */
    public Mono<List<Product>> searchProducts(String ingredientName) {
        String searchUrl = buildSearchUrl();
        ProductSearchRequest requestBody = new ProductSearchRequest(ingredientName);

        // Primary API call with very long timeout
        Mono<List<Product>> apiCall = webClient.post()
                .uri(searchUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        clientResponse -> {
                            logger.warn("HTTP Error {} for {}", clientResponse.statusCode(), ingredientName);
                            return Mono.error(new RuntimeException("HTTP " + clientResponse.statusCode()));
                        })
                .bodyToMono(ProductApiResponse.class)
                .map(response -> processApiResponse(response, ingredientName))
                .timeout(Duration.ofSeconds(75)) // 75 second timeout per request
                .onErrorResume(error -> {
                    logger.warn("Direct API call failed for {}: {} - Trying fallback", ingredientName, error.getMessage());
                    return getFallbackProducts(ingredientName);
                });

        // Use flow control with fallback
        return flowControlService.executeWithFlowControl(
                "search-" + ingredientName,
                apiCall
        ).onErrorResume(error -> {
            logger.error("Flow controlled API call failed for {}: {}", ingredientName, error.getMessage());
            return getFallbackProducts(ingredientName);
        });
    }

    /**
     * Fallback method when API completely fails
     */
    private Mono<List<Product>> getFallbackProducts(String ingredientName) {
        logger.info("🆘 Using fallback for: {}", ingredientName);
        // Return empty list instead of failing completely
        return Mono.just(Collections.emptyList());
    }

    /**
     * Find the best value product from a list of products.
     * Priority: price per gram > quantity value > lowest price
     *
     * @param products list of products to evaluate
     * @return Optional containing the best product, or empty if none found
     */
    public Optional<Product> findBestProduct(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return Optional.empty();
        }

        List<Product> validProducts = filterValidProducts(products);
        if (validProducts.isEmpty()) {
            return Optional.empty();
        }

        return findBestValueProduct(validProducts);
    }

    /**
     * Get detailed product information formatted for external services.
     *
     * @param product the product to extract information from
     * @return map containing detailed product information
     */
    public Map<String, Object> getDetailedProductInfo(Product product) {
        Map<String, Object> info = new HashMap<>();

        addBasicProductInfo(info, product);
        addQuantityInfo(info, product);
        addPricingInfo(info, product);
        addShopInfo(info, product);
        addQualityInfo(info, product);

        return info;
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Build the search URL for the product API.
     */
    private String buildSearchUrl() {
        return productsApiBaseUrl + "/tokopedia/search";
    }

    /**
     * Handle API error responses.
     */
    private Mono<? extends Throwable> handleApiError(ClientResponse clientResponse,
                                                     String ingredientName) {
        return clientResponse.bodyToMono(String.class)
                .flatMap(errorBody -> Mono.error(new RuntimeException(
                        String.format("API error for %s: %s - %s",
                                ingredientName, clientResponse.statusCode(), errorBody))));
    }

    /**
     * Process the API response and enrich products with quantity information.
     */
    private List<Product> processApiResponse(ProductApiResponse response, String ingredientName) {
        if (response == null || response.getProducts() == null) {
            logger.debug("No products found for: {}", ingredientName);
            return Collections.emptyList();
        }

        List<Product> products = response.getProducts();
        logger.debug("Found {} products for: {}", products.size(), ingredientName);

        return products.stream()
                .map(this::enrichProductWithQuantityInfo)
                .collect(Collectors.toList());
    }

    /**
     * Enrich a single product with quantity and price per gram information.
     */
    private Product enrichProductWithQuantityInfo(Product product) {
        if (product == null || product.getName() == null) {
            return product;
        }

        try {
            ProductQuantity quantity = quantityParsingService.parseQuantityFromName(product.getName());
            product.setQuantity(quantity);

            calculatePricePerGram(product, quantity);

        } catch (Exception e) {
            logger.warn("Error enriching product {}: {}", product.getName(), e.getMessage());
            product.setQuantity(new ProductQuantity(product.getName()));
        }

        return product;
    }

    /**
     * Calculate and set price per gram if applicable.
     */
    private void calculatePricePerGram(Product product, ProductQuantity quantity) {
        if (product.getPrice() != null && quantity != null && quantity.isWeightBased()) {
            Double pricePerGram = quantityParsingService.calculatePricePerGram(
                    product.getPrice().getNumber(), quantity);

            if (pricePerGram != null) {
                product.setPricePerGram(pricePerGram);
                logger.debug("Calculated price per gram for {}: Rp {}/gram",
                        product.getName(), String.format("%.2f", pricePerGram));
            }
        }
    }

    /**
     * Filter out products with invalid prices.
     */
    private List<Product> filterValidProducts(List<Product> products) {
        return products.stream()
                .filter(p -> p.getPrice() != null && p.getPrice().getNumber() > 0)
                .collect(Collectors.toList());
    }

    /**
     * Find the best value product using prioritized criteria.
     */
    private Optional<Product> findBestValueProduct(List<Product> validProducts) {
        // First priority: Best price per gram
        Optional<Product> bestByWeight = findBestByPricePerGram(validProducts);
        if (bestByWeight.isPresent()) {
            logBestProduct(bestByWeight.get(), "price per gram");
            return bestByWeight;
        }

        // Second priority: Best quantity value
        Optional<Product> bestByQuantity = findBestByQuantityValue(validProducts);
        if (bestByQuantity.isPresent()) {
            logBestProduct(bestByQuantity.get(), "quantity value");
            return bestByQuantity;
        }

        // Third priority: Lowest price
        Optional<Product> cheapest = findCheapest(validProducts);
        if (cheapest.isPresent()) {
            logBestProduct(cheapest.get(), "lowest price");
        }

        return cheapest;
    }

    /**
     * Find product with best price per gram.
     */
    private Optional<Product> findBestByPricePerGram(List<Product> products) {
        return products.stream()
                .filter(p -> p.getPricePerGram() != null && p.getPricePerGram() > 0)
                .min(Comparator.comparingDouble(Product::getPricePerGram));
    }

    /**
     * Find product with best quantity value (price divided by quantity).
     */
    private Optional<Product> findBestByQuantityValue(List<Product> products) {
        return products.stream()
                .filter(p -> p.getQuantity() != null && p.getQuantity().getAmount() != null)
                .min(Comparator.comparingDouble(this::calculateQuantityValue));
    }

    /**
     * Calculate quantity value score (lower is better).
     */
    private double calculateQuantityValue(Product product) {
        double quantity = product.getQuantity().getAmount();
        return quantity > 0 ? product.getPrice().getNumber() / quantity : Double.MAX_VALUE;
    }

    /**
     * Find the cheapest product.
     */
    private Optional<Product> findCheapest(List<Product> products) {
        return products.stream()
                .min(Comparator.comparingDouble(p -> p.getPrice().getNumber()));
    }

    /**
     * Log the selected best product.
     */
    private void logBestProduct(Product product, String criteria) {
        logger.debug("Best product by {}: {} - {}",
                criteria, product.getName(), product.getPrice().getText());
    }

    /**
     * Handle search errors gracefully.
     */
    private Mono<List<Product>> handleSearchError(Throwable error, String ingredientName) {
        logger.error("Error searching for {}: {}", ingredientName, error.getMessage());
        return Mono.just(Collections.emptyList());
    }

    // ==================== INFO MAPPING METHODS ====================

    /**
     * Add basic product information to info map.
     */
    private void addBasicProductInfo(Map<String, Object> info, Product product) {
        info.put("name", product.getName());
        if (product.getPrice() != null) {
            info.put("price", product.getPrice().getNumber());
            info.put("priceText", product.getPrice().getText());
        }
    }

    /**
     * Add quantity information to info map.
     */
    private void addQuantityInfo(Map<String, Object> info, Product product) {
        if (product.getQuantity() != null) {
            info.put("quantity", product.getQuantity().getDisplayText());
            info.put("quantityAmount", product.getQuantity().getAmount());
            info.put("quantityUnit", product.getQuantity().getUnit());
            info.put("isWeightBased", product.getQuantity().isWeightBased());

            if (product.getQuantity().getGramEquivalent() != null) {
                info.put("gramEquivalent", product.getQuantity().getGramEquivalent());
            }
        }
    }

    /**
     * Add pricing information to info map.
     */
    private void addPricingInfo(Map<String, Object> info, Product product) {
        if (product.getPricePerGram() != null) {
            info.put("pricePerGram", product.getPricePerGram());
            info.put("pricePerGramText", "Rp " + String.format("%.2f", product.getPricePerGram()) + "/gram");
        }
    }

    /**
     * Add shop information to info map.
     */
    private void addShopInfo(Map<String, Object> info, Product product) {
        if (product.getShop() != null) {
            info.put("shopName", product.getShop().getName());
            info.put("shopCity", product.getShop().getCity());
        }
    }

    /**
     * Add quality-related information to info map.
     */
    private void addQualityInfo(Map<String, Object> info, Product product) {
        if (product.getDescription() != null && !product.getDescription().isEmpty()) {
            info.put("description", product.getDescription());
        }

        if (product.getRating() != null && product.getRating() > 0) {
            info.put("rating", product.getRating());
        }

        if (product.getSoldCount() != null && product.getSoldCount() > 0) {
            info.put("soldCount", product.getSoldCount());
        }
    }
}
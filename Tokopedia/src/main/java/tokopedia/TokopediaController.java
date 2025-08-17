package tokopedia;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

// REST controller for Tokopedia product search and information extraction
@RestController
@Tag(name = "Tokopedia Product Search", description = "Search products on Tokopedia with weight extraction and price calculations")
public class TokopediaController {

    private final WebClient webClient;
    private final TokopediaApiProperties apiProperties;
    private final ObjectMapper objectMapper;
    private final WeightExtractor weightExtractor;
    private final Semaphore requestSemaphore = new Semaphore(2); // Limit concurrent requests

    public TokopediaController(@Qualifier("webClient") WebClient webClient,
                               TokopediaApiProperties apiProperties,
                               ObjectMapper objectMapper,
                               WeightExtractor weightExtractor) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.objectMapper = objectMapper;
        this.weightExtractor = weightExtractor;
    }

    // Search for products with filtered response and weight extraction
    @PostMapping(value = "/tokopedia/search",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Search products with weight extraction",
            description = "Search for products on Tokopedia and return filtered results with weight extraction and price per gram calculations",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Array of ingredient search requests containing ingredient names and Tokopedia search terms",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "array", implementation = IngredientRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Data Search Example",
                                            description = "Search for ingredients with full raw data response",
                                            value = """
                                            [
                                              {
                                                "ingredientName": "Rice",
                                                "tokopediaName": "beras premium"
                                              },
                                              {
                                                "ingredientName": "Cooking Oil",
                                                "tokopediaName": "minyak goreng"
                                              }
                                            ]
                                            """
                                    )
                            }
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Search completed successfully",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = IngredientRequest.class),
                                    examples = {@ExampleObject(
                                            name = "Successful Tokopedia Search Response",
                                            description = "Sample successful response for Tokopedia search",
                                            value = """
                                            {
                                                              "failedSearches": 0,
                                                              "weightExtractionStats": {
                                                                "highConfidenceExtractions": 2,
                                                                "extractionRate": 100,
                                                                "totalProducts": 2,
                                                                "highConfidenceRate": 100,
                                                                "productsWithWeight": 2
                                                              },
                                                              "totalProductsFound": 2,
                                                              "success": true,
                                                              "successfulSearches": 2,
                                                              "totalIngredients": 2,
                                                              "ingredients": [
                                                                {
                                                                  "tokopediaName": "beras premium",
                                                                  "ingredientName": "Rice",
                                                                  "searchSuccess": true,
                                                                  "productCount": 1,
                                                                  "products": [
                                                                    {
                                                                      "shopName": "AEON Fresh",
                                                                      "priceNumber": 120000,
                                                                      "weight": {
                                                                        "originalText": "5 Kg",
                                                                        "unit": "kg",
                                                                        "confidence": 100,
                                                                        "pricePerGram": 24,
                                                                        "grams": 5000
                                                                      },
                                                                      "productUrl": "https://www.tokopedia.com/aeon-fresh/sumo-beras-premium-merah-5-kg-5-kg-e6480?extParam=ivf%3Dfalse%26keyword%3Dberas+premium%26search_id%3D20250817091522577BCC914F9E552414IV%26src%3Dsearch%26whid%3D17630104",
                                                                      "shopUrl": "https://www.tokopedia.com/aeon-fresh",
                                                                      "productName": "Sumo Beras Premium Merah 5 Kg"
                                                                    }
                                                                  ]
                                                                },
                                                                {
                                                                  "tokopediaName": "minyak goreng",
                                                                  "ingredientName": "Cooking Oil",
                                                                  "searchSuccess": true,
                                                                  "productCount": 1,
                                                                  "products": [
                                                                    {
                                                                      "shopName": "ROSABEL22",
                                                                      "priceNumber": 115320,
                                                                      "weight": {
                                                                        "originalText": "2 liter",
                                                                        "unit": "liter",
                                                                        "confidence": 90,
                                                                        "pricePerGram": 58,
                                                                        "grams": 2000
                                                                      },
                                                                      "productUrl": "https://www.tokopedia.com/rosabel22/minyak-goreng-sunco-2-liter-isi-6-pcs-1-dus-1732155526152554465?extParam=ivf%3Dfalse%26keyword%3Dminyak+goreng%26search_id%3D20250817091524577BCC914F9E55028FIW%26src%3Dsearch",
                                                                      "shopUrl": "https://www.tokopedia.com/rosabel22",
                                                                      "productName": "MINYAK goreng sunco 2 liter isi 6 pcs 1 DUS"
                                                                    }
                                                                  ]
                                                                }
                                                              ],
                                                              "timestamp": 1755422125100
                                                            }
                                    """
                                    )}
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid request format",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = IngredientRequest.class),
                                    examples = {@ExampleObject(
                                            name = "Invalid request format",
                                            description = "Sample failed response for Tokopedia request",
                                            value = """
                                            {
                                            "success": false,
                                            "ingredients": [],
                                            "error": "Invalid request format: Unexpected end-of-input within/between Object entries\\n at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 4, column: 1] (through reference chain: java.util.ArrayList[0])",
                                            "timestamp": 1755422874646
                                            }
                                    """
                                    )}
                            )
                    )
            }
    )
    public Mono<ResponseEntity<Map<String, Object>>> searchProducts(
            @Parameter(
                    description = "JSON array of ingredient search requests",
                    content = @Content(
                            examples = @ExampleObject(
                                    value = "[{\"ingredientName\": \"Tomato\", \"tokopediaName\": \"tomat segar\"}]"
                            )
                    )
            )
            @RequestBody String requestBody) {

        List<IngredientRequest> ingredientRequests;
        try {
            if (requestBody.trim().startsWith("[")) {
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            } else {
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
                .flatMap(requests -> performBatchSearch(requests, true)) // Apply filtering WITH weight extraction
                .doFinally(signalType -> requestSemaphore.release())
                .onErrorResume(error -> {
                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    // Search for products returning full raw data from Tokopedia API
    @PostMapping(value = "/tokopedia/search/full",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Search products with full raw data",
            description = "Search for products on Tokopedia and return complete unfiltered response from Tokopedia's GraphQL API",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Array of ingredient search requests containing ingredient names and Tokopedia search terms",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "array", implementation = IngredientRequest.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Full Data Search Example",
                                            description = "Search for ingredients with full raw data response",
                                            value = """
                                            [
                                              {
                                                "ingredientName": "Rice",
                                                "tokopediaName": "beras premium"
                                              },
                                              {
                                                "ingredientName": "Cooking Oil",
                                                "tokopediaName": "minyak goreng"
                                              }
                                            ]
                                            """
                                    )
                            }
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Search completed successfully",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = IngredientRequest.class),
                                    examples = {@ExampleObject(
                                            name = "Successful Tokopedia Search Response",
                                            description = "Sample successful response for Tokopedia search",
                                            value = """
                                            {
                                                              "failedSearches": 0,
                                                              "totalProductsFound": 2,
                                                              "success": true,
                                                              "successfulSearches": 2,
                                                              "totalIngredients": 2,
                                                              "ingredients": [
                                                                {
                                                                  "tokopediaName": "beras premium",
                                                                  "ingredientName": "Rice",
                                                                  "searchSuccess": true,
                                                                  "productCount": 1,
                                                                  "products": [
                                                                    {
                                                                      "oldID": 14709498546,
                                                                      "id": "14709498546",
                                                                      "ttsProductID": "1731550033924818270",
                                                                      "name": "Sumo Beras Premium Merah 5 Kg",
                                                                      "url": "https://www.tokopedia.com/aeon-fresh/sumo-beras-premium-merah-5-kg-5-kg-e6480?extParam=ivf%3Dfalse%26keyword%3Dberas+premium%26search_id%3D2025081709294911B9842E0A271F062WA7%26src%3Dsearch%26whid%3D17630104",
                                                                      "applink": "tokopedia://product/14709498546?extParam=ivf%3Dfalse%26keyword%3Dberas+premium%26search_id%3D2025081709294911B9842E0A271F062WA7%26src%3Dsearch%26whid%3D17630104",
                                                                      "mediaURL": {
                                                                        "image": "https://images.tokopedia.net/img/cache/200-square/VqbcmM/2024/7/15/2c921053-b501-412a-80c7-5952f4241cf7.jpg",
                                                                        "image300": "https://images.tokopedia.net/img/cache/300-square/VqbcmM/2024/7/15/2c921053-b501-412a-80c7-5952f4241cf7.jpg",
                                                                        "videoCustom": "",
                                                                        "__typename": "SearchProductV5MediaURL"
                                                                      },
                                                                      "shop": {
                                                                        "oldID": 16096303,
                                                                        "id": "16096303",
                                                                        "ttsSellerID": "7496204712222624094",
                                                                        "name": "AEON Fresh",
                                                                        "url": "https://www.tokopedia.com/aeon-fresh",
                                                                        "city": "Jakarta Timur",
                                                                        "tier": 2,
                                                                        "__typename": "SearchProductV5Shop"
                                                                      },
                                                                      "stock": {
                                                                        "ttsSKUID": "1731550033924949342",
                                                                        "__typename": "SearchProductV5Stock"
                                                                      },
                                                                      "badge": {
                                                                        "oldID": 4,
                                                                        "id": "4",
                                                                        "title": "Jakarta Timur",
                                                                        "url": "https://images.tokopedia.net/img/official_store_badge.png",
                                                                        "__typename": "SearchProductV5Badge"
                                                                      },
                                                                      "price": {
                                                                        "text": "Rp120.000",
                                                                        "number": 120000,
                                                                        "range": "",
                                                                        "original": "Rp130.000",
                                                                        "discountPercentage": 0,
                                                                        "__typename": "SearchProductV5Price"
                                                                      },
                                                                      "freeShipping": {
                                                                        "url": "",
                                                                        "__typename": "SearchProductV5FreeShipping"
                                                                      },
                                                                      "labelGroups": [
                                                                        {
                                                                          "position": "ri_product_credibility",
                                                                          "title": "250+ terjual",
                                                                          "type": "",
                                                                          "url": "",
                                                                          "styles": [],
                                                                          "__typename": "SearchProductV5LabelGroups"
                                                                        },
                                                                        {
                                                                          "position": "ri_ribbon",
                                                                          "title": "8%",
                                                                          "type": "red",
                                                                          "url": "",
                                                                          "styles": [],
                                                                          "__typename": "SearchProductV5LabelGroups"
                                                                        }
                                                                      ],
                                                                      "labelGroupsVariant": [],
                                                                      "category": {
                                                                        "oldID": 35,
                                                                        "id": "35",
                                                                        "name": "Makanan & Minuman",
                                                                        "breadcrumb": "makanan-minuman/beras-shirataki-dan-porang/beras-putih",
                                                                        "gaKey": "/searchproduct/makanan-minuman/beras-shirataki-dan-porang/beras-putih/beras+premium/aeon-fresh/sumo-beras-premium-merah-5-kg-5-kg-e6480",
                                                                        "__typename": "SearchProductV5Category"
                                                                      },
                                                                      "rating": "5.0",
                                                                      "wishlist": false,
                                                                      "ads": {
                                                                        "id": "",
                                                                        "productClickURL": "",
                                                                        "productViewURL": "",
                                                                        "productWishlistURL": "",
                                                                        "tag": 0,
                                                                        "__typename": "SearchProductV5Ads"
                                                                      },
                                                                      "meta": {
                                                                        "oldParentID": 14392649068,
                                                                        "parentID": "14392649068",
                                                                        "oldWarehouseID": 17630104,
                                                                        "warehouseID": "17630104",
                                                                        "isImageBlurred": false,
                                                                        "isPortrait": false,
                                                                        "__typename": "SearchProductV5ProductMeta"
                                                                      },
                                                                      "__typename": "searchProductV5Product"
                                                                    }
                                                                  ]
                                                                },
                                                                {
                                                                  "tokopediaName": "minyak goreng",
                                                                  "ingredientName": "Cooking Oil",
                                                                  "searchSuccess": true,
                                                                  "productCount": 1,
                                                                  "products": [
                                                                    {
                                                                      "oldID": 102065217613,
                                                                      "id": "102065217613",
                                                                      "ttsProductID": "1732155526152554465",
                                                                      "name": "MINYAK goreng sunco 2 liter isi 6 pcs 1 DUS",
                                                                      "url": "https://www.tokopedia.com/rosabel22/minyak-goreng-sunco-2-liter-isi-6-pcs-1-dus-1732155526152554465?extParam=ivf%3Dfalse%26keyword%3Dminyak+goreng%26search_id%3D2025081709295094F6D7E04A4D452728W2%26src%3Dsearch",
                                                                      "applink": "tokopedia://product/102065217613?extParam=ivf%3Dfalse%26keyword%3Dminyak+goreng%26search_id%3D2025081709295094F6D7E04A4D452728W2%26src%3Dsearch",
                                                                      "mediaURL": {
                                                                        "image": "https://images.tokopedia.net/img/cache/200-square/aphluv/1997/1/1/e26a5add8d784320911b4054146c40f4~.jpeg",
                                                                        "image300": "https://images.tokopedia.net/img/cache/300-square/aphluv/1997/1/1/e26a5add8d784320911b4054146c40f4~.jpeg",
                                                                        "videoCustom": "",
                                                                        "__typename": "SearchProductV5MediaURL"
                                                                      },
                                                                      "shop": {
                                                                        "oldID": 7496212388160638000,
                                                                        "id": "7496212388160637921",
                                                                        "ttsSellerID": "7496212388160637921",
                                                                        "name": "ROSABEL22",
                                                                        "url": "https://www.tokopedia.com/rosabel22",
                                                                        "city": "Bogor",
                                                                        "tier": 1,
                                                                        "__typename": "SearchProductV5Shop"
                                                                      },
                                                                      "stock": {
                                                                        "ttsSKUID": "1732155580942944225",
                                                                        "__typename": "SearchProductV5Stock"
                                                                      },
                                                                      "badge": {
                                                                        "oldID": 2,
                                                                        "id": "2",
                                                                        "title": "Bogor",
                                                                        "url": "",
                                                                        "__typename": "SearchProductV5Badge"
                                                                      },
                                                                      "price": {
                                                                        "text": "Rp115.320",
                                                                        "number": 115320,
                                                                        "range": "",
                                                                        "original": "Rp186.000",
                                                                        "discountPercentage": 0,
                                                                        "__typename": "SearchProductV5Price"
                                                                      },
                                                                      "freeShipping": {
                                                                        "url": "",
                                                                        "__typename": "SearchProductV5FreeShipping"
                                                                      },
                                                                      "labelGroups": [
                                                                        {
                                                                          "position": "ri_product_credibility",
                                                                          "title": "27 terjual",
                                                                          "type": "",
                                                                          "url": "",
                                                                          "styles": [],
                                                                          "__typename": "SearchProductV5LabelGroups"
                                                                        },
                                                                        {
                                                                          "position": "ri_ribbon",
                                                                          "title": "38%",
                                                                          "type": "red",
                                                                          "url": "",
                                                                          "styles": [],
                                                                          "__typename": "SearchProductV5LabelGroups"
                                                                        }
                                                                      ],
                                                                      "labelGroupsVariant": [],
                                                                      "category": {
                                                                        "oldID": 35,
                                                                        "id": "35",
                                                                        "name": "Makanan & Minuman",
                                                                        "breadcrumb": "makanan-minuman/bumbu-bahan-masakan/minyak",
                                                                        "gaKey": "/searchproduct/makanan-minuman/bumbu-bahan-masakan/minyak/minyak+goreng/rosabel22/minyak-goreng-sunco-2-liter-isi-6-pcs-1-dus-1732155526152554465",
                                                                        "__typename": "SearchProductV5Category"
                                                                      },
                                                                      "rating": "1.0",
                                                                      "wishlist": false,
                                                                      "ads": {
                                                                        "id": "",
                                                                        "productClickURL": "",
                                                                        "productViewURL": "",
                                                                        "productWishlistURL": "",
                                                                        "tag": 0,
                                                                        "__typename": "SearchProductV5Ads"
                                                                      },
                                                                      "meta": {
                                                                        "oldParentID": 0,
                                                                        "parentID": "0",
                                                                        "oldWarehouseID": 20523051,
                                                                        "warehouseID": "20523051",
                                                                        "isImageBlurred": false,
                                                                        "isPortrait": false,
                                                                        "__typename": "SearchProductV5ProductMeta"
                                                                      },
                                                                      "__typename": "searchProductV5Product"
                                                                    }
                                                                  ]
                                                                }
                                                              ],
                                                              "timestamp": 1755422991800
                                                            }
                                    """
                                    )}
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid request format",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = IngredientRequest.class),
                                    examples = {@ExampleObject(
                                            name = "Invalid request format",
                                            description = "Sample failed response for Tokopedia request",
                                            value = """
                                            {
                                            "success": false,
                                            "ingredients": [],
                                            "error": "Invalid request format: Unexpected end-of-input within/between Object entries\\n at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 4, column: 1] (through reference chain: java.util.ArrayList[0])",
                                            "timestamp": 1755422874646
                                            }
                                    """
                                    )}
                            )
                    )
            }
    )
    public Mono<ResponseEntity<Map<String, Object>>> searchProductsFull(@RequestBody String requestBody) {

        List<IngredientRequest> ingredientRequests;
        try {
            if (requestBody.trim().startsWith("[")) {
                ingredientRequests = objectMapper.readValue(requestBody,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, IngredientRequest.class));
            } else {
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
                .flatMap(requests -> performBatchSearch(requests, false)) // No filtering, RAW data only
                .doFinally(signalType -> requestSemaphore.release())
                .onErrorResume(error -> {
                    Map<String, Object> errorResponse = createErrorResponse(error);
                    return Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(errorResponse));
                });
    }

    // Performs batch search operations for multiple ingredients
    private Mono<ResponseEntity<Map<String, Object>>> performBatchSearch(List<IngredientRequest> ingredientRequests, boolean applyFiltering) {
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

    // Performs a single product search on Tokopedia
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

    // Creates an ingredient result object combining the original request with search results
    private Map<String, Object> createIngredientResult(IngredientRequest ingredient, List<Map<String, Object>> products) {
        Map<String, Object> result = new HashMap<>();
        result.put("ingredientName", ingredient.getIngredientName());
        result.put("tokopediaName", ingredient.getTokopediaName());
        result.put("products", products);
        result.put("productCount", products.size());
        result.put("searchSuccess", !products.isEmpty());
        return result;
    }

    // Creates a batch success response for raw data searches (without weight extraction)
    private Map<String, Object> createBatchSuccessResponse(List<Map<String, Object>> allResults) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("totalIngredients", allResults.size());
        response.put("timestamp", System.currentTimeMillis());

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

    // Creates an enhanced batch success response with weight extraction statistics
    private Map<String, Object> createBatchSuccessResponseWithWeights(List<Map<String, Object>> allResults) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("totalIngredients", allResults.size());
        response.put("timestamp", System.currentTimeMillis());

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

    // Builds the GraphQL request body for Tokopedia product search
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

    // Parses the raw GraphQL response from Tokopedia API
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

    // Filters and enhances product data with weight extraction
    private List<Map<String, Object>> filterProductFields(List<Map<String, Object>> fullProducts) {
        List<Map<String, Object>> filteredProducts = new ArrayList<>();

        for (Map<String, Object> fullProduct : fullProducts) {
            Map<String, Object> filteredProduct = new HashMap<>();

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

            // Extract weight information using WeightExtractor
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

    // Creates an error response map for failed requests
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

    // Health check endpoint for monitoring application status
    @GetMapping("/health")
    @Operation(
            summary = "Health check",
            description = "Returns the current health status of the application",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Application is healthy",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = HealthResponse.class)
                    )
            )
    )
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("availableSlots", requestSemaphore.availablePermits());
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

    // Health check response model
    @Schema(description = "Health check response")
    public static class HealthResponse {
        @Schema(description = "Application status", example = "UP")
        private String status;

        @Schema(description = "Available request slots for rate limiting", example = "2")
        private Integer availableSlots;

        @Schema(description = "Timestamp of health check", example = "1642608000000")
        private Long timestamp;

        // Getters and setters omitted for brevity
    }

    // Request class for ingredient search operations
    @Schema(description = "Ingredient search request containing ingredient name and Tokopedia search term")
    public static class IngredientRequest {

        @Schema(description = "Human-readable name of the ingredient", example = "Tomato")
        private String ingredientName;

        @Schema(description = "Tokopedia-optimized search term for this ingredient", example = "tomat segar")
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

    // Response models for better API documentation
    @Schema(description = "Weight extraction information")
    public static class WeightInfo {
        @Schema(description = "Weight in grams", example = "1000")
        private Integer grams;

        @Schema(description = "Original text that was matched", example = "1kg")
        private String originalText;

        @Schema(description = "Unit that was extracted", example = "kg")
        private String unit;

        @Schema(description = "Confidence score (0-100)", example = "85")
        private Integer confidence;

        @Schema(description = "Price per gram in rupiah", example = "15")
        private Integer pricePerGram;

        // Getters and setters omitted for brevity
    }

    @Schema(description = "Product information")
    public static class ProductInfo {
        @Schema(description = "Product name", example = "Tomat Segar Organik 1kg")
        private String productName;

        @Schema(description = "Product URL on Tokopedia")
        private String productUrl;

        @Schema(description = "Shop name", example = "Toko Sayur Fresh")
        private String shopName;

        @Schema(description = "Shop URL on Tokopedia")
        private String shopUrl;

        @Schema(description = "Price in rupiah", example = "15000")
        private Integer priceNumber;

        @Schema(description = "Weight extraction information")
        private WeightInfo weight;

        // Getters and setters omitted for brevity
    }

    @Schema(description = "Search response for ingredients")
    public static class SearchResponse {
        @Schema(description = "Whether the search was successful", example = "true")
        private Boolean success;

        @Schema(description = "Total number of ingredients searched", example = "2")
        private Integer totalIngredients;

        @Schema(description = "Total products found across all ingredients", example = "5")
        private Integer totalProductsFound;

        @Schema(description = "Number of successful searches", example = "2")
        private Long successfulSearches;

        @Schema(description = "Number of failed searches", example = "0")
        private Long failedSearches;

        @Schema(description = "Timestamp of the search", example = "1642608000000")
        private Long timestamp;

        @Schema(description = "Weight extraction statistics (only for filtered searches)")
        private Map<String, Object> weightExtractionStats;

        @Schema(description = "List of ingredient search results")
        private List<Map<String, Object>> ingredients;

        // Getters and setters omitted for brevity
    }

    // Legacy request class for backward compatibility
    @Deprecated
    @Schema(description = "Legacy product search request - use IngredientRequest instead")
    public static class ProductSearchRequest {

        @Schema(description = "The product name to search for")
        private String productName;

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }
    }
}
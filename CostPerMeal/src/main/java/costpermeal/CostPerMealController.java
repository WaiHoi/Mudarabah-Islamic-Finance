package costpermeal;

import com.fasterxml.jackson.databind.ObjectMapper;
import costpermeal.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * REST Controller for meal cost calculation services.
 */
@RestController
@RequestMapping("/CostPerMeal")
@Tag(name = "CostPerMeal", description = "APIs for calculating meal costs from recipes and available ingredients")
public class CostPerMealController {

    private final ObjectMapper objectMapper;
    private final CostCalculationService costCalculationService;

    public CostPerMealController(ObjectMapper objectMapper, CostCalculationService costCalculationService) {
        this.objectMapper = objectMapper;
        this.costCalculationService = costCalculationService;
    }

    @Operation(
            summary = "Calculate meal cost",
            description = "Accepts raw JSON strings, automatically extracts recipe and ingredient data, and calculates total cost"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Cost calculation completed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostCalculationResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input format or parsing error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CostCalculationResponse.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Missing Fields Error",
                                            value = """
                                            {
                                              "success": false,
                                              "totalCost": 0.0,
                                              "missingIngredients": [],
                                              "calculatedIngredients": [],
                                              "errorMessage": "Could not extract recipe and available ingredients from input",
                                              "timestamp": 1692000000000
                                            }
                                            """
                                    ),
                                    @ExampleObject(
                                            name = "Empty Recipe and Ingredients Error",
                                            value = """
                                            {
                                              "success": false,
                                              "totalCost": 0.0,
                                              "missingIngredients": [],
                                              "calculatedIngredients": [],
                                              "errorMessage": "null",
                                              "timestamp": 1692000000000
                                            }
                                            """
                                    )
                            }
                    )
            )
    })
    @PostMapping(value = "/calculate",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CostCalculationResponse> calculateMealCost(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Raw input containing recipe and available ingredients JSON arrays",
                    required = true,
                    content = @Content(
                            mediaType = "text/plain",
                            examples = @ExampleObject(
                                    name = "Sample Raw Input",
                                    summary = "Recipe and available ingredients as raw JSON",
                                    description = "Two JSON arrays: first for recipe ingredients, second for available products",
                                    value = """
                                [{"ingredientName":"tepung terigu","ingredientGrams":50},{"ingredientName":"air","ingredientGrams":30},{"ingredientName":"telur","ingredientGrams":25},{"ingredientName":"gula pasir","ingredientGrams":15},{"ingredientName":"mentega","ingredientGrams":10},{"ingredientName":"susu kental manis","ingredientGrams":15},{"ingredientName":"garam","ingredientGrams":1}]
                                
                                [{"tokopediaName":"tepung terigu","ingredientName":"tepung terigu","searchSuccess":true,"productCount":1,"products":[{"shopName":"KUCEN MART","priceNumber":11000,"weight":{"originalText":"1 KG","unit":"kg","confidence":100,"pricePerGram":11,"grams":1000},"productUrl":"https://www.tokopedia.com/kucen/tepung-terigu-segitiga-biru-1-kg?extParam=ivf%3Dfalse%26keyword%3Dtepung+terigu%26search_id%3D2025073010200411B9842E0A271F215DYI%26src%3Dsearch","shopUrl":"https://www.tokopedia.com/kucen","productName":"TEPUNG TERIGU SEGITIGA BIRU 1 KG"}]},{"tokopediaName":"gula pasir","ingredientName":"gula pasir","searchSuccess":true,"productCount":1,"products":[{"shopName":"Primo Supermarket CITOS","priceNumber":17500,"weight":{"originalText":"1 KG","unit":"kg","confidence":100,"pricePerGram":18,"grams":1000},"productUrl":"https://www.tokopedia.com/primocitos/gulaku-gula-tebu-premium-putih-1-kg-gula-pasir-1731138077773366330?extParam=ivf%3Dfalse%26keyword%3Dgula+pasir%26search_id%3D202507301020066855456E2FE46A10EIRP%26src%3Dsearch","shopUrl":"https://www.tokopedia.com/primocitos","productName":"GULAKU GULA TEBU PREMIUM PUTIH 1 KG - GULA PASIR"}]},{"tokopediaName":"susu cair","ingredientName":"susu cair","searchSuccess":true,"productCount":1,"products":[{"shopName":"My Happy Baby Shop_NEW","priceNumber":18707,"weight":{"originalText":"1000 ml","unit":"ml","confidence":100,"pricePerGram":19,"grams":1000},"productUrl":"https://www.tokopedia.com/tweetybabyshop/susu-ultra-milk-full-cream-coklat-1000-ml-1-liter-full-free-ongkir-plain-full-crea?extParam=ivf%3Dfalse%26keyword%3Dsusu+cair%26search_id%3D20250730102007320722549D17512CD4YJ%26src%3Dsearch","shopUrl":"https://www.tokopedia.com/tweetybabyshop","productName":"Susu ULTRA MILK FULL CREAM / COKLAT 1000 ml (1 liter) FULL FREE ONGKIR"}]}]
                                """
                            )
                    )
            )
            @RequestBody String rawInput) {

        try {
            System.out.println("🔧 Cost calculation service called");
            System.out.println("📏 Raw input length: " + rawInput.length());

            String[] parts = extractJsonParts(rawInput);
            if (parts == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("Could not extract recipe and available ingredients from input"));
            }

            String recipeIngredientsString = parts[0];
            String availableIngredientsString = parts[1];

            System.out.println("✅ Extracted recipe ingredients length: " + recipeIngredientsString.length());
            System.out.println("✅ Extracted available ingredients length: " + availableIngredientsString.length());

            return processIngredients(recipeIngredientsString, availableIngredientsString);

        } catch (Exception e) {
            System.err.println("❌ Calculation error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(createErrorResponse("Calculation error: " + e.getMessage()));
        }
    }

    @Operation(
            summary = "Health check",
            description = "Returns service health status and basic information"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Service is healthy",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    example = """
                    {
                      "status": "UP",
                      "service": "CostPerMeal Calculator",
                      "timestamp": 1692000000000
                    }
                    """
                            )
                    )
            )
    })
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "CostPerMeal Calculator");
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }

    // Extract recipe and available ingredients JSON strings from raw input
    private String[] extractJsonParts(String rawInput) {
        try {
            int firstArrayStart = rawInput.indexOf('[');
            if (firstArrayStart == -1) return null;

            int firstArrayEnd = findMatchingBracket(rawInput, firstArrayStart);
            if (firstArrayEnd == -1) return null;

            String firstArray = rawInput.substring(firstArrayStart, firstArrayEnd + 1);

            int secondArrayStart = rawInput.indexOf('[', firstArrayEnd + 1);
            if (secondArrayStart == -1) return null;

            int secondArrayEnd = findMatchingBracket(rawInput, secondArrayStart);
            if (secondArrayEnd == -1) return null;

            String secondArray = rawInput.substring(secondArrayStart, secondArrayEnd + 1);

            System.out.println("🔍 First array length: " + firstArray.length());
            System.out.println("🔍 Second array length: " + secondArray.length());

            return new String[]{firstArray, secondArray};

        } catch (Exception e) {
            System.err.println("❌ Error extracting JSON parts: " + e.getMessage());
            return null;
        }
    }

    // Find matching closing bracket for JSON parsing
    private int findMatchingBracket(String text, int startIndex) {
        int count = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = startIndex; i < text.length(); i++) {
            char c = text.charAt(i);

            if (escaped) {
                escaped = false;
                continue;
            }

            if (c == '\\') {
                escaped = true;
                continue;
            }

            if (c == '"') {
                inString = !inString;
                continue;
            }

            if (!inString) {
                if (c == '[') count++;
                else if (c == ']') count--;

                if (count == 0) return i;
            }
        }

        return -1;
    }

    // Process ingredients and calculate costs
    private ResponseEntity<CostCalculationResponse> processIngredients(String recipeIngredientsString, String availableIngredientsString) {
        try {
            List<RecipeIngredient> recipeIngredients = objectMapper.readValue(recipeIngredientsString,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, RecipeIngredient.class));
            System.out.println("✅ Parsed " + recipeIngredients.size() + " recipe ingredients");

            List<AvailableIngredient> availableIngredients = objectMapper.readValue(availableIngredientsString,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, AvailableIngredient.class));
            System.out.println("✅ Parsed " + availableIngredients.size() + " available ingredients");

            CostCalculationResponse response = costCalculationService.calculateCost(recipeIngredients, availableIngredients);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ Processing error: " + e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("Processing error: " + e.getMessage()));
        }
    }

    // Create error response object
    private CostCalculationResponse createErrorResponse(String errorMessage) {
        CostCalculationResponse response = new CostCalculationResponse();
        response.setSuccess(false);
        response.setTotalCost(0.0);
        response.setMissingIngredients(Collections.emptyList());
        response.setCalculatedIngredients(Collections.emptyList());
        response.setErrorMessage(errorMessage);
        response.setTimestamp(System.currentTimeMillis());
        return response;
    }
}
package costpermeal.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import costpermeal.dto.*;
import costpermeal.service.CostCalculationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/CostPerMeal")
public class CostPerMealController {

    private final ObjectMapper objectMapper;
    private final CostCalculationService costCalculationService;

    public CostPerMealController(ObjectMapper objectMapper, CostCalculationService costCalculationService) {
        this.objectMapper = objectMapper;
        this.costCalculationService = costCalculationService;
    }

    /**
     * AUTO-ESCAPE AND CALCULATE: Send your unescaped JSON arrays and get results
     */
    @PostMapping(value = "/escape-and-calculate",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CostCalculationResponse> escapeAndCalculate(@RequestBody String rawInput) {

        try {
            System.out.println("🔧 Auto-escape utility called");
            System.out.println("📝 Raw input length: " + rawInput.length());

            // Parse the raw input to extract the two JSON strings
            String[] parts = extractJsonParts(rawInput);
            if (parts == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("Could not extract recipe and available ingredients from input"));
            }

            String recipeIngredientsString = parts[0];
            String availableIngredientsString = parts[1];

            System.out.println("✅ Extracted recipe ingredients length: " + recipeIngredientsString.length());
            System.out.println("✅ Extracted available ingredients length: " + availableIngredientsString.length());

            // Parse and calculate
            return processIngredients(recipeIngredientsString, availableIngredientsString);

        } catch (Exception e) {
            System.err.println("❌ Auto-escape error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(createErrorResponse("Auto-escape error: " + e.getMessage()));
        }
    }

    /**
     * REGULAR CALCULATE ENDPOINT (for properly escaped JSON)
     */
    @PostMapping(value = "/calculate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CostCalculationResponse> calculateMealCost(@RequestBody Map<String, String> request) {

        try {
            String recipeIngredientsString = request.get("recipeIngredients");
            String availableIngredientsString = request.get("availableIngredients");

            if (recipeIngredientsString == null || availableIngredientsString == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("Both recipeIngredients and availableIngredients are required"));
            }

            return processIngredients(recipeIngredientsString, availableIngredientsString);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Calculate error: " + e.getMessage()));
        }
    }

    /**
     * Extract recipe and available ingredients JSON strings from raw input
     */
    private String[] extractJsonParts(String rawInput) {
        try {
            // Look for the two main JSON arrays in the input
            int firstArrayStart = rawInput.indexOf('[');
            if (firstArrayStart == -1) return null;

            int firstArrayEnd = findMatchingBracket(rawInput, firstArrayStart);
            if (firstArrayEnd == -1) return null;

            String firstArray = rawInput.substring(firstArrayStart, firstArrayEnd + 1);

            // Find the second array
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

    /**
     * Find matching closing bracket
     */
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

    /**
     * Common processing logic for ingredients
     */
    private ResponseEntity<CostCalculationResponse> processIngredients(String recipeIngredientsString, String availableIngredientsString) {
        try {
            // Parse recipe ingredients
            List<RecipeIngredient> recipeIngredients = objectMapper.readValue(recipeIngredientsString,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, RecipeIngredient.class));
            System.out.println("✅ Parsed " + recipeIngredients.size() + " recipe ingredients");

            // Parse available ingredients
            List<AvailableIngredient> availableIngredients = objectMapper.readValue(availableIngredientsString,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, AvailableIngredient.class));
            System.out.println("✅ Parsed " + availableIngredients.size() + " available ingredients");

            // Calculate cost
            CostCalculationResponse response = costCalculationService.calculateCost(recipeIngredients, availableIngredients);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ Processing error: " + e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("Processing error: " + e.getMessage()));
        }
    }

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

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "CostPerMeal Calculator");
        health.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(health);
    }
}
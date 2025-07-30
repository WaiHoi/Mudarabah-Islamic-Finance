package net.lab.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.lab.dto.*;
import net.lab.service.CostCalculationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/cost-per-meal")
public class CostPerMealController {

    private final ObjectMapper objectMapper;
    private final CostCalculationService costCalculationService;

    public CostPerMealController(ObjectMapper objectMapper, CostCalculationService costCalculationService) {
        this.objectMapper = objectMapper;
        this.costCalculationService = costCalculationService;
    }

    /**
     * Utility endpoint to escape JSON strings for use in request body
     */
    @PostMapping(value = "/escape-json", produces = "application/json")
    public Map<String, Object> escapeJsonString(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String jsonToEscape = request.get("jsonString");
            if (jsonToEscape == null) {
                response.put("error", "Missing 'jsonString' field in request body");
                return response;
            }

            // Escape the JSON string for use in another JSON
            String escaped = escapeJsonForString(jsonToEscape);

            response.put("original", jsonToEscape);
            response.put("escaped", escaped);
            response.put("usage", "Use the 'escaped' value in your request body");
            response.put("example", createExample(escaped));

        } catch (Exception e) {
            response.put("error", "Error escaping JSON: " + e.getMessage());
        }

        return response;
    }

    /**
     * Utility to validate if a string is valid JSON
     */
    @PostMapping(value = "/validate-json", produces = "application/json")
    public Map<String, Object> validateJson(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String jsonToValidate = request.get("jsonString");
            if (jsonToValidate == null) {
                response.put("error", "Missing 'jsonString' field in request body");
                return response;
            }

            // Try to parse the JSON
            objectMapper.readTree(jsonToValidate);

            response.put("valid", true);
            response.put("message", "JSON is valid");
            response.put("length", jsonToValidate.length());

        } catch (Exception e) {
            response.put("valid", false);
            response.put("message", "JSON is invalid");
            response.put("error", e.getMessage());
        }

        return response;
    }

    /**
     * Escape JSON string for embedding in another JSON string
     */
    private String escapeJsonForString(String json) {
        return json.replace("\\", "\\\\")   // Escape backslashes first
                .replace("\"", "\\\"")     // Escape quotes
                .replace("\n", "\\n")      // Escape newlines
                .replace("\r", "\\r")      // Escape carriage returns
                .replace("\t", "\\t");     // Escape tabs
    }

    /**
     * Create example usage
     */
    private Map<String, String> createExample(String escapedJson) {
        Map<String, String> example = new HashMap<>();
        example.put("recipeIngredients", "[{\"ingredientName\":\"tepung terigu\",\"ingredientGrams\":100}]");
        example.put("availableIngredients", escapedJson);
        return example;
    }

    @PostMapping(value = "/calculate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CostCalculationResponse> calculateMealCost(@RequestBody CostCalculationRequest request) {

        try {
            // Parse recipe ingredients (string 1) with better error handling
            List<RecipeIngredient> recipeIngredients;
            if (request.getRecipeIngredients() == null || request.getRecipeIngredients().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(createErrorResponse("Recipe ingredients string is required"));
            }

            try {
                recipeIngredients = parseRecipeIngredients(request.getRecipeIngredients());
                System.out.println("✅ Parsed " + recipeIngredients.size() + " recipe ingredients");
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(createErrorResponse("Error parsing recipe ingredients: " + e.getMessage()));
            }

            // Parse available ingredients (string 2) with better error handling
            AvailableIngredientsResponse availableIngredients;
            if (request.getAvailableIngredients() == null || request.getAvailableIngredients().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(createErrorResponse("Available ingredients string is required"));
            }

            try {
                availableIngredients = parseAvailableIngredients(request.getAvailableIngredients());
                System.out.println("✅ Parsed " + (availableIngredients.getIngredients() != null ? availableIngredients.getIngredients().size() : 0) + " available ingredients");
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(createErrorResponse("Error parsing available ingredients: " + e.getMessage()));
            }

            // Calculate cost
            CostCalculationResponse response = costCalculationService.calculateCost(recipeIngredients, availableIngredients);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ Unexpected error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(createErrorResponse("Unexpected error: " + e.getMessage()));
        }
    }

    /**
     * Parse recipe ingredients string with detailed logging
     */
    private List<RecipeIngredient> parseRecipeIngredients(String ingredientsStr) throws Exception {
        System.out.println("🔍 Parsing recipe ingredients string (length: " + ingredientsStr.length() + ")");
        System.out.println("📝 First 100 chars: " + ingredientsStr.substring(0, Math.min(100, ingredientsStr.length())));

        List<RecipeIngredient> ingredients = objectMapper.readValue(ingredientsStr,
                objectMapper.getTypeFactory().constructCollectionType(List.class, RecipeIngredient.class));

        // Log parsed ingredients
        for (RecipeIngredient ingredient : ingredients) {
            System.out.println("  📌 Recipe: " + ingredient.getIngredientName() + " = " + ingredient.getIngredientGrams() + "g");
        }

        return ingredients;
    }

    /**
     * Parse available ingredients string with detailed logging and flexible format handling
     */
    private AvailableIngredientsResponse parseAvailableIngredients(String ingredientsStr) throws Exception {
        System.out.println("🔍 Parsing available ingredients string (length: " + ingredientsStr.length() + ")");
        System.out.println("📝 First 100 chars: " + ingredientsStr.substring(0, Math.min(100, ingredientsStr.length())));

        String trimmed = ingredientsStr.trim();
        AvailableIngredientsResponse response;

        if (trimmed.startsWith("[")) {
            // Direct array format - wrap it in a response object
            System.out.println("📋 Detected array format, wrapping in response object");
            List<AvailableIngredient> ingredientsList = objectMapper.readValue(trimmed,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, AvailableIngredient.class));

            response = new AvailableIngredientsResponse();
            response.setSuccess(true);
            response.setIngredients(ingredientsList);
        } else if (trimmed.startsWith("{")) {
            // Object format
            System.out.println("📦 Detected object format");
            response = objectMapper.readValue(trimmed, AvailableIngredientsResponse.class);
        } else {
            throw new IllegalArgumentException("Invalid format: expected JSON array [] or object {}");
        }

        // Log parsed available ingredients with detailed info
        if (response.getIngredients() != null) {
            for (AvailableIngredient ingredient : response.getIngredients()) {
                System.out.println("  🛒 Available: " + ingredient.getIngredientName());
                if (ingredient.getProducts() != null) {
                    for (Product product : ingredient.getProducts()) {
                        if (product.getWeight() != null) {
                            System.out.println("    💰 Product: " + product.getProductName() +
                                    " | Price/gram: " + product.getWeight().getPricePerGram() +
                                    " | Total grams: " + product.getWeight().getGrams());
                        } else {
                            System.out.println("    ⚠️  Product: " + product.getProductName() + " (no weight data)");
                        }
                    }
                } else {
                    System.out.println("    ⚠️  No products found");
                }
            }
        }

        return response;
    }

    // Debug endpoint to inspect what ingredients are being extracted
    @PostMapping(value = "/debug-ingredients",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> debugIngredients(@RequestBody CostCalculationRequest request) {
        Map<String, Object> debugInfo = new HashMap<>();

        try {
            // Parse and debug recipe ingredients
            if (request.getRecipeIngredients() != null) {
                List<RecipeIngredient> recipeIngredients = parseRecipeIngredients(request.getRecipeIngredients());
                List<Map<String, Object>> recipeDebug = new ArrayList<>();

                for (RecipeIngredient ingredient : recipeIngredients) {
                    Map<String, Object> info = new HashMap<>();
                    info.put("originalName", ingredient.getIngredientName());
                    info.put("normalizedName", ingredient.getIngredientName().toLowerCase().trim());
                    info.put("requiredGrams", ingredient.getIngredientGrams());
                    recipeDebug.add(info);
                }

                debugInfo.put("recipeIngredients", recipeDebug);
                debugInfo.put("recipeCount", recipeIngredients.size());
            }

            // Parse and debug available ingredients
            if (request.getAvailableIngredients() != null) {
                AvailableIngredientsResponse availableIngredients = parseAvailableIngredients(request.getAvailableIngredients());
                List<Map<String, Object>> availableDebug = new ArrayList<>();

                if (availableIngredients.getIngredients() != null) {
                    for (AvailableIngredient ingredient : availableIngredients.getIngredients()) {
                        Map<String, Object> info = new HashMap<>();
                        info.put("originalName", ingredient.getIngredientName());
                        info.put("normalizedName", ingredient.getIngredientName() != null ?
                                ingredient.getIngredientName().toLowerCase().trim() : null);

                        List<Map<String, Object>> productsInfo = new ArrayList<>();
                        if (ingredient.getProducts() != null) {
                            for (Product product : ingredient.getProducts()) {
                                Map<String, Object> productInfo = new HashMap<>();
                                productInfo.put("productName", product.getProductName());
                                productInfo.put("priceNumber", product.getPriceNumber());

                                if (product.getWeight() != null) {
                                    Map<String, Object> weightInfo = new HashMap<>();
                                    weightInfo.put("originalText", product.getWeight().getOriginalText());
                                    weightInfo.put("unit", product.getWeight().getUnit());
                                    weightInfo.put("grams", product.getWeight().getGrams());
                                    weightInfo.put("pricePerGram", product.getWeight().getPricePerGram());
                                    productInfo.put("weight", weightInfo);
                                }

                                productsInfo.add(productInfo);
                            }
                        }

                        info.put("products", productsInfo);
                        info.put("productCount", productsInfo.size());
                        availableDebug.add(info);
                    }
                }

                debugInfo.put("availableIngredients", availableDebug);
                debugInfo.put("availableCount", availableDebug.size());
                debugInfo.put("success", availableIngredients.isSuccess());
            }

            debugInfo.put("status", "success");
            debugInfo.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(debugInfo);

        } catch (Exception e) {
            debugInfo.put("status", "error");
            debugInfo.put("error", e.getMessage());
            debugInfo.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.badRequest().body(debugInfo);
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
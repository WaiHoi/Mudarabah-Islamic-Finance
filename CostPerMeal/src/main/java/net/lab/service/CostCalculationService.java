package net.lab.service;

import net.lab.dto.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CostCalculationService {

    /**
     * Calculates the total cost of a meal based on recipe requirements and available ingredient prices
     *
     * @param recipeIngredients List of ingredients with required amounts from String 1
     * @param availableIngredients Available ingredient data with prices from String 2
     * @return Cost calculation response with total cost and missing ingredients
     */
    public CostCalculationResponse calculateCost(List<RecipeIngredient> recipeIngredients,
                                                 AvailableIngredientsResponse availableIngredients) {

        CostCalculationResponse response = new CostCalculationResponse();
        response.setTimestamp(System.currentTimeMillis());

        System.out.println("🧮 Starting cost calculation...");

        // Check if available ingredients response is successful
        if (!availableIngredients.isSuccess() || availableIngredients.getIngredients() == null) {
            System.err.println("❌ Available ingredients data is invalid or unsuccessful");
            response.setSuccess(false);
            response.setErrorMessage("Available ingredients data is not valid or unsuccessful");
            response.setTotalCost(0.0);
            response.setMissingIngredients(extractIngredientNames(recipeIngredients));
            response.setCalculatedIngredients(Collections.emptyList());
            return response;
        }

        // Create enhanced ingredient mapping with detailed extraction
        Map<String, IngredientDetails> ingredientDetailsMap = createEnhancedIngredientMap(availableIngredients.getIngredients());

        List<String> missingIngredients = new ArrayList<>();
        List<CalculatedIngredient> calculatedIngredients = new ArrayList<>();
        double totalCost = 0.0;

        System.out.println("🔍 Processing " + recipeIngredients.size() + " recipe ingredients:");

        // Process each recipe ingredient with detailed logging
        for (RecipeIngredient recipeIngredient : recipeIngredients) {
            String ingredientName = normalizeIngredientName(recipeIngredient.getIngredientName());
            System.out.println("  🔎 Looking for: " + recipeIngredient.getIngredientName() + " (" + recipeIngredient.getIngredientGrams() + "g)");

            // Try to find matching available ingredient with enhanced matching
            IngredientDetails matchedDetails = findBestMatch(ingredientName, ingredientDetailsMap);

            if (matchedDetails == null) {
                System.out.println("    ❌ Not found");
                missingIngredients.add(recipeIngredient.getIngredientName());
                continue;
            }

            System.out.println("    ✅ Matched with: " + matchedDetails.originalName);
            System.out.println("    💰 Price per gram: " + matchedDetails.pricePerGram);
            System.out.println("    📦 Product: " + matchedDetails.productName);

            // Calculate cost for this ingredient
            double requiredGrams = recipeIngredient.getIngredientGrams();
            double pricePerGram = matchedDetails.pricePerGram;
            double ingredientCost = requiredGrams * pricePerGram;

            totalCost += ingredientCost;
            System.out.println("    💵 Cost: " + requiredGrams + "g × " + pricePerGram + " = " + ingredientCost);

            // Add to calculated ingredients
            calculatedIngredients.add(new CalculatedIngredient(
                    recipeIngredient.getIngredientName(),
                    requiredGrams,
                    pricePerGram,
                    ingredientCost,
                    matchedDetails.productName
            ));
        }

        // Set response data
        response.setSuccess(true);
        response.setTotalCost(Math.round(totalCost * 100.0) / 100.0); // Round to 2 decimal places
        response.setMissingIngredients(missingIngredients);
        response.setCalculatedIngredients(calculatedIngredients);

        System.out.println("🏁 Calculation complete:");
        System.out.println("  💰 Total cost: " + response.getTotalCost());
        System.out.println("  ✅ Found: " + calculatedIngredients.size() + " ingredients");
        System.out.println("  ❌ Missing: " + missingIngredients.size() + " ingredients");

        if (!missingIngredients.isEmpty()) {
            response.setErrorMessage("Some ingredients could not be found: " + String.join(", ", missingIngredients));
            System.out.println("  📝 Missing ingredients: " + String.join(", ", missingIngredients));
        }

        return response;
    }

    /**
     * Enhanced ingredient details for better extraction
     */
    private static class IngredientDetails {
        String originalName;
        String normalizedName;
        double pricePerGram;
        String productName;
        double availableGrams;
        double totalPrice;

        IngredientDetails(String originalName, String normalizedName, double pricePerGram,
                          String productName, double availableGrams, double totalPrice) {
            this.originalName = originalName;
            this.normalizedName = normalizedName;
            this.pricePerGram = pricePerGram;
            this.productName = productName;
            this.availableGrams = availableGrams;
            this.totalPrice = totalPrice;
        }
    }

    /**
     * Create enhanced ingredient mapping with detailed extraction
     */
    private Map<String, IngredientDetails> createEnhancedIngredientMap(List<AvailableIngredient> ingredients) {
        Map<String, IngredientDetails> map = new HashMap<>();

        System.out.println("📊 Creating enhanced ingredient mapping:");

        for (AvailableIngredient ingredient : ingredients) {
            if (ingredient.getIngredientName() == null) continue;

            String originalName = ingredient.getIngredientName();
            String normalizedName = normalizeIngredientName(originalName);

            // Extract best product details
            Product bestProduct = getBestProduct(ingredient.getProducts());
            if (bestProduct != null && bestProduct.getWeight() != null) {
                Weight weight = bestProduct.getWeight();

                IngredientDetails details = new IngredientDetails(
                        originalName,
                        normalizedName,
                        weight.getPricePerGram(),
                        bestProduct.getProductName() != null ? bestProduct.getProductName() : "Unknown Product",
                        weight.getGrams(),
                        bestProduct.getPriceNumber()
                );

                map.put(normalizedName, details);

                System.out.println("  📋 " + originalName + " → " + details.pricePerGram + "/gram (" + details.availableGrams + "g available)");
            } else {
                System.out.println("  ⚠️  " + originalName + " → No valid product/weight data");
            }
        }

        return map;
    }

    /**
     * Enhanced ingredient matching with fuzzy logic
     */
    private IngredientDetails findBestMatch(String ingredientName, Map<String, IngredientDetails> detailsMap) {
        // Direct match first
        IngredientDetails directMatch = detailsMap.get(ingredientName);
        if (directMatch != null) {
            System.out.println("    🎯 Direct match found");
            return directMatch;
        }

        // Fuzzy matching with scoring
        IngredientDetails bestMatch = null;
        int bestScore = 0;
        String bestMatchKey = "";

        for (Map.Entry<String, IngredientDetails> entry : detailsMap.entrySet()) {
            String availableName = entry.getKey();
            int score = calculateMatchScore(ingredientName, availableName);

            if (score > bestScore) {
                bestScore = score;
                bestMatch = entry.getValue();
                bestMatchKey = availableName;
            }
        }

        if (bestMatch != null && bestScore > 0) {
            System.out.println("    🔍 Fuzzy match: '" + ingredientName + "' → '" + bestMatchKey + "' (score: " + bestScore + ")");
            return bestMatch;
        }

        return null;
    }

    /**
     * Calculate match score between two ingredient names
     */
    private int calculateMatchScore(String search, String available) {
        // Exact match
        if (search.equals(available)) return 100;

        // Contains match
        if (search.contains(available) || available.contains(search)) return 80;

        // Word overlap
        String[] searchWords = search.split("\\s+");
        String[] availableWords = available.split("\\s+");

        int commonWords = 0;
        for (String searchWord : searchWords) {
            for (String availableWord : availableWords) {
                if (searchWord.equals(availableWord)) {
                    commonWords++;
                    break;
                }
            }
        }

        if (commonWords > 0) {
            return 60 + (commonWords * 10);
        }

        return 0;
    }

    private Map<String, AvailableIngredient> createIngredientMap(List<AvailableIngredient> ingredients) {
        Map<String, AvailableIngredient> map = new HashMap<>();
        for (AvailableIngredient ingredient : ingredients) {
            if (ingredient.getIngredientName() != null) {
                String normalizedName = normalizeIngredientName(ingredient.getIngredientName());
                map.put(normalizedName, ingredient);
            }
        }
        return map;
    }

    private String normalizeIngredientName(String name) {
        if (name == null) return "";
        return name.toLowerCase().trim();
    }

    private AvailableIngredient findMatchingIngredient(String ingredientName, Map<String, AvailableIngredient> availableMap) {
        // Direct match first
        AvailableIngredient directMatch = availableMap.get(ingredientName);
        if (directMatch != null) {
            return directMatch;
        }

        // Fuzzy matching - check if ingredient name contains or is contained in available ingredients
        for (Map.Entry<String, AvailableIngredient> entry : availableMap.entrySet()) {
            String availableName = entry.getKey();

            // Check if names contain each other (partial matching)
            if (ingredientName.contains(availableName) || availableName.contains(ingredientName)) {
                return entry.getValue();
            }
        }

        return null;
    }

    private Product getBestProduct(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return null;
        }

        // Return the first product with valid weight data
        for (Product product : products) {
            if (product.getWeight() != null && product.getWeight().getPricePerGram() > 0) {
                return product;
            }
        }

        return null;
    }

    private List<String> extractIngredientNames(List<RecipeIngredient> recipeIngredients) {
        List<String> names = new ArrayList<>();
        for (RecipeIngredient ingredient : recipeIngredients) {
            names.add(ingredient.getIngredientName());
        }
        return names;
    }
}
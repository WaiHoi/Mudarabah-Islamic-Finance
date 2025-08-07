package costpermeal;

import costpermeal.dto.*;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service class responsible for calculating the total cost of preparing a meal/recipe.
 *
 * This service implements the core business logic for cost calculation by matching
 * recipe ingredients against available products and computing total meal costs.
 * The service uses exact string matching (case-insensitive) to ensure precise
 * ingredient identification and reliable cost calculations.
 *
 * Key Functionality:
 * - Exact ingredient name matching (no fuzzy matching)
 * - Cost calculation based on price per gram
 * - Best product selection for each ingredient
 * - Missing ingredient identification and reporting
 * - Detailed cost breakdown generation
 *
 * Algorithm Overview:
 * 1. Normalize ingredient names for exact matching
 * 2. Match recipe ingredients against available ingredients
 * 3. Select best-priced products for matched ingredients
 * 4. Calculate individual ingredient costs based on required quantities
 * 5. Generate comprehensive response with totals and missing items
 *
 * The service prioritizes accuracy and transparency, providing detailed
 * logging and comprehensive error handling for reliable cost calculations.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
@Service
public class CostCalculationService {

    public CostCalculationResponse calculateCost(List<RecipeIngredient> recipeIngredients,
                                                 List<AvailableIngredient> availableIngredients) {

        CostCalculationResponse response = new CostCalculationResponse();
        response.setTimestamp(System.currentTimeMillis());

        System.out.println("🧮 Starting cost calculation with EXACT MATCHING only...");

        // Create ingredient name mapping for quick lookup - EXACT MATCH ONLY
        Map<String, AvailableIngredient> ingredientMap = createExactMatchMap(availableIngredients);

        List<String> missingIngredients = new ArrayList<>();
        List<CalculatedIngredient> calculatedIngredients = new ArrayList<>();
        double totalCost = 0.0;

        System.out.println("🔍 Processing " + recipeIngredients.size() + " recipe ingredients:");

        // Process each recipe ingredient with EXACT MATCHING ONLY
        for (RecipeIngredient recipeIngredient : recipeIngredients) {
            String requiredIngredientName = normalizeIngredientName(recipeIngredient.getIngredientName());

            System.out.println("  🔎 Looking for EXACT match: '" + recipeIngredient.getIngredientName() + "' (normalized: '" + requiredIngredientName + "')");

            // EXACT MATCH ONLY
            AvailableIngredient matchedIngredient = ingredientMap.get(requiredIngredientName);

            if (matchedIngredient == null) {
                System.out.println("    ❌ No EXACT match found - adding to missing ingredients");
                missingIngredients.add(recipeIngredient.getIngredientName());
                continue;
            }

            System.out.println("    ✅ EXACT match found: " + matchedIngredient.getIngredientName());

            // Get best product with price per gram
            Product bestProduct = getBestProduct(matchedIngredient.getProducts());
            if (bestProduct == null || bestProduct.getWeight() == null) {
                System.out.println("    ⚠️  No valid product/price data - adding to missing ingredients");
                missingIngredients.add(recipeIngredient.getIngredientName());
                continue;
            }

            // Calculate cost
            double requiredGrams = recipeIngredient.getIngredientGrams();
            double pricePerGram = bestProduct.getWeight().getPricePerGram();
            double ingredientCost = requiredGrams * pricePerGram;

            totalCost += ingredientCost;

            System.out.println("    💰 Price per gram: " + pricePerGram);
            System.out.println("    📦 Product: " + bestProduct.getProductName());
            System.out.println("    💵 Cost: " + requiredGrams + "g × " + pricePerGram + " = " + ingredientCost);

            // Add to calculated ingredients
            calculatedIngredients.add(new CalculatedIngredient(
                    recipeIngredient.getIngredientName(),
                    requiredGrams,
                    pricePerGram,
                    ingredientCost,
                    bestProduct.getProductName()
            ));
        }

        // Set response
        response.setSuccess(true);
        response.setTotalCost(Math.round(totalCost * 100.0) / 100.0);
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
     * Create exact match mapping only - no fuzzy matching
     */
    private Map<String, AvailableIngredient> createExactMatchMap(List<AvailableIngredient> ingredients) {
        Map<String, AvailableIngredient> map = new HashMap<>();

        System.out.println("📊 Creating EXACT MATCH ingredient mapping:");

        for (AvailableIngredient ingredient : ingredients) {
            // Only include ingredients with successful search results
            if (ingredient.getIngredientName() != null && ingredient.isSearchSuccess()) {
                String normalizedName = normalizeIngredientName(ingredient.getIngredientName());
                map.put(normalizedName, ingredient);

                System.out.println("  📋 '" + ingredient.getIngredientName() + "' → '" + normalizedName + "'");
            }
        }

        System.out.println("📊 Total available for exact matching: " + map.size() + " ingredients");
        return map;
    }

    /**
     * Normalize ingredient name for exact matching (just lowercase and trim)
     */
    private String normalizeIngredientName(String name) {
        if (name == null) return "";
        return name.toLowerCase().trim();
    }

    /**
     * Get the best product with valid weight and price data
     */
    private Product getBestProduct(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return null;
        }

        // Return the first product with valid weight and price data
        for (Product product : products) {
            if (product.getWeight() != null && product.getWeight().getPricePerGram() > 0) {
                return product;
            }
        }

        return null;
    }
}
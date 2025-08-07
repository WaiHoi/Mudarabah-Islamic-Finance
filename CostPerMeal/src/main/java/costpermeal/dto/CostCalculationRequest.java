package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Data Transfer Object for cost calculation requests.
 *
 * This class handles incoming requests for meal cost calculations by accepting
 * raw JSON data for both recipe ingredients and available ingredients.
 *
 * The class uses JsonNode to handle flexible JSON parsing, allowing the system
 * to process various JSON structures before converting them to strongly-typed
 * objects for calculation.
 *
 * Key features:
 * - Flexible JSON input handling
 * - Support for raw JSON parsing
 * - Used as input for cost calculation endpoints
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
public class CostCalculationRequest {

    @JsonProperty("recipeIngredients")
    private JsonNode recipeIngredientsRaw;

    @JsonProperty("availableIngredients")
    private JsonNode availableIngredientsRaw;

    // Getters for raw JsonNode (used internally for parsing)
    public JsonNode getRecipeIngredientsRaw() {
        return recipeIngredientsRaw;
    }

    public void setRecipeIngredientsRaw(JsonNode recipeIngredientsRaw) {
        this.recipeIngredientsRaw = recipeIngredientsRaw;
    }

    public JsonNode getAvailableIngredientsRaw() {
        return availableIngredientsRaw;
    }

    public void setAvailableIngredientsRaw(JsonNode availableIngredientsRaw) {
        this.availableIngredientsRaw = availableIngredientsRaw;
    }
}
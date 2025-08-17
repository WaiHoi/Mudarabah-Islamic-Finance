// CostCalculationRequest.java
package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request object for cost calculation with flexible JSON parsing.
 */
@Schema(description = "Cost calculation request with raw JSON ingredients data")
public class CostCalculationRequest {

    @Schema(description = "Recipe ingredients as JSON string", example = "[{\"ingredientName\":\"tomato\",\"ingredientGrams\":100}]")
    @JsonProperty("recipeIngredients")
    private JsonNode recipeIngredientsRaw;

    @Schema(description = "Available ingredients as JSON string")
    @JsonProperty("availableIngredients")
    private JsonNode availableIngredientsRaw;

    // Getters and setters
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
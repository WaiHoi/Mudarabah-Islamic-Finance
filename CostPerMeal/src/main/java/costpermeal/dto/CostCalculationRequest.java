package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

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
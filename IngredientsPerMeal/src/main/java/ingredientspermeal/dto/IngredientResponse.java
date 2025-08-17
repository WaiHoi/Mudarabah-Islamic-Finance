package ingredientspermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for ingredient information with name and quantity in grams
 */
@Schema(description = "Ingredient with name and quantity information")
public class IngredientResponse {

    @JsonProperty("ingredientName")
    @Schema(description = "Name of the ingredient in Indonesian", example = "beras")
    private String ingredientName;

    @JsonProperty("ingredientGrams")
    @Schema(description = "Quantity of the ingredient in grams for one serving", example = "100")
    private Integer ingredientGrams;

    public IngredientResponse() {}

    public IngredientResponse(String ingredientName, Integer ingredientGrams) {
        this.ingredientName = ingredientName;
        this.ingredientGrams = ingredientGrams;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public Integer getIngredientGrams() {
        return ingredientGrams;
    }

    public void setIngredientGrams(Integer ingredientGrams) {
        this.ingredientGrams = ingredientGrams;
    }

    @Override
    public String toString() {
        return String.format("IngredientResponse{ingredientName='%s', ingredientGrams=%d}",
                ingredientName, ingredientGrams);
    }
}
// RecipeIngredient.java
package costpermeal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents an ingredient required for a recipe with name and quantity.
 */
@Schema(description = "Recipe ingredient with name and required quantity in grams")
public class RecipeIngredient {

    @Schema(description = "Name of the ingredient", example = "tomato", required = true)
    private String ingredientName;

    @Schema(description = "Required quantity in grams", example = "100.0", required = true)
    private double ingredientGrams;

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public double getIngredientGrams() {
        return ingredientGrams;
    }

    public void setIngredientGrams(double ingredientGrams) {
        this.ingredientGrams = ingredientGrams;
    }
}
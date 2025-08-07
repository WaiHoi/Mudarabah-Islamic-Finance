package costpermeal.dto;

/**
 * Data Transfer Object representing an ingredient required for a recipe.
 *
 * This class models the ingredients specified in a recipe, including
 * the ingredient name and the required quantity in grams. It serves as
 * the input specification for what needs to be costed when calculating
 * the total price of preparing a meal.
 *
 * Key Features:
 * - Simple ingredient specification with name and quantity
 * - Standardized weight measurement (grams) for consistent calculations
 * - Used as input for cost calculation algorithms
 *
 * The ingredient name is used for matching against available products,
 * while the gram quantity determines how much of each ingredient is
 * needed to calculate the proportional cost from available products.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
public class RecipeIngredient {
    private String ingredientName;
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
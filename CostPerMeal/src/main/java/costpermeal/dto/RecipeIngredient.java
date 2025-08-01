package costpermeal.dto;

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
package costpermeal.dto;

/**
 * Data Transfer Object representing a calculated ingredient with cost information.
 *
 * This class encapsulates the result of a cost calculation for a single ingredient
 * in a recipe. It includes the required amount, price per unit, total cost, and
 * the source product used for pricing.
 *
 * Used as part of the response when calculating the total cost of a meal/recipe,
 * providing detailed breakdown of each ingredient's contribution to the total cost.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
public class CalculatedIngredient {
    private String ingredientName;
    private double requiredGrams;
    private double pricePerGram;
    private double totalCost;
    private String productName;

    public CalculatedIngredient() {}

    public CalculatedIngredient(String ingredientName, double requiredGrams, double pricePerGram, double totalCost, String productName) {
        this.ingredientName = ingredientName;
        this.requiredGrams = requiredGrams;
        this.pricePerGram = pricePerGram;
        this.totalCost = totalCost;
        this.productName = productName;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public double getRequiredGrams() {
        return requiredGrams;
    }

    public void setRequiredGrams(double requiredGrams) {
        this.requiredGrams = requiredGrams;
    }

    public double getPricePerGram() {
        return pricePerGram;
    }

    public void setPricePerGram(double pricePerGram) {
        this.pricePerGram = pricePerGram;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(double totalCost) {
        this.totalCost = totalCost;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }
}
// CalculatedIngredient.java
package costpermeal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents a calculated ingredient with cost breakdown details.
 */
@Schema(description = "Calculated ingredient with cost details and source product")
public class CalculatedIngredient {

    @Schema(description = "Name of the ingredient", example = "tomato")
    private String ingredientName;

    @Schema(description = "Required quantity in grams", example = "100.0")
    private double requiredGrams;

    @Schema(description = "Price per gram", example = "10.0")
    private double pricePerGram;

    @Schema(description = "Total cost for this ingredient", example = "1000.0")
    private double totalCost;

    @Schema(description = "Name of the product used for pricing", example = "Fresh Tomatoes 500g")
    private String productName;

    public CalculatedIngredient() {}

    public CalculatedIngredient(String ingredientName, double requiredGrams, double pricePerGram, double totalCost, String productName) {
        this.ingredientName = ingredientName;
        this.requiredGrams = requiredGrams;
        this.pricePerGram = pricePerGram;
        this.totalCost = totalCost;
        this.productName = productName;
    }

    // Getters and setters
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
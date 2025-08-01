package ingredientspermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response DTO for ingredient information containing name and quantity in grams.
 */
public class IngredientResponse {

    @JsonProperty("ingredientName")
    private String ingredientName;

    @JsonProperty("ingredientGrams")
    private Integer ingredientGrams;

    // Default constructor
    public IngredientResponse() {}

    // Constructor
    public IngredientResponse(String ingredientName, Integer ingredientGrams) {
        this.ingredientName = ingredientName;
        this.ingredientGrams = ingredientGrams;
    }

    // Getters and setters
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
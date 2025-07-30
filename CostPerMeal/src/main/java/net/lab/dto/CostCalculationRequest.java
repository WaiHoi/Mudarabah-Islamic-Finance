package net.lab.dto;

public class CostCalculationRequest {
    private String recipeIngredients;    // String 1 - JSON array of recipe ingredients
    private String availableIngredients; // String 2 - JSON object of available ingredients

    public String getRecipeIngredients() {
        return recipeIngredients;
    }

    public void setRecipeIngredients(String recipeIngredients) {
        this.recipeIngredients = recipeIngredients;
    }

    public String getAvailableIngredients() {
        return availableIngredients;
    }

    public void setAvailableIngredients(String availableIngredients) {
        this.availableIngredients = availableIngredients;
    }
}
package costpermeal.dto;

import java.util.List;

public class CostCalculationResponse {
    private boolean success;
    private double totalCost;
    private List<String> missingIngredients;
    private List<CalculatedIngredient> calculatedIngredients;
    private String errorMessage;
    private long timestamp;

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(double totalCost) {
        this.totalCost = totalCost;
    }

    public List<String> getMissingIngredients() {
        return missingIngredients;
    }

    public void setMissingIngredients(List<String> missingIngredients) {
        this.missingIngredients = missingIngredients;
    }

    public List<CalculatedIngredient> getCalculatedIngredients() {
        return calculatedIngredients;
    }

    public void setCalculatedIngredients(List<CalculatedIngredient> calculatedIngredients) {
        this.calculatedIngredients = calculatedIngredients;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
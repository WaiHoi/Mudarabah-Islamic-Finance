package costpermeal.dto;

import java.util.List;

/**
 * Data Transfer Object representing the response from a cost calculation operation.
 *
 * This class encapsulates all information returned after calculating the cost
 * of a meal/recipe, including success status, total cost, detailed ingredient
 * calculations, and any missing ingredients that couldn't be priced.
 *
 * Response Structure:
 * - Success indicator and error handling
 * - Total calculated cost for the entire recipe
 * - Detailed breakdown of each successfully calculated ingredient
 * - List of ingredients that couldn't be found or priced
 * - Timestamp for request tracking
 *
 * Used by REST endpoints to provide comprehensive cost analysis results
 * to clients requesting meal cost calculations.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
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
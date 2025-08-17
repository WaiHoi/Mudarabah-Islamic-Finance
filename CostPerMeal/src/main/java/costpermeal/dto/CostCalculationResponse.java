// CostCalculationResponse.java
package costpermeal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Response object containing cost calculation results and ingredient breakdown.
 */
@Schema(description = "Cost calculation response with total cost and ingredient details")
public class CostCalculationResponse {

    @Schema(description = "Whether the calculation was successful", example = "true")
    private boolean success;

    @Schema(description = "Total calculated cost for the recipe", example = "15.75")
    private double totalCost;

    @Schema(description = "List of ingredients that could not be found or priced")
    private List<String> missingIngredients;

    @Schema(description = "List of successfully calculated ingredients with costs")
    private List<CalculatedIngredient> calculatedIngredients;

    @Schema(description = "Error message if calculation failed")
    private String errorMessage;

    @Schema(description = "Timestamp when calculation was performed", example = "1692000000000")
    private long timestamp;

    // Getters and setters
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
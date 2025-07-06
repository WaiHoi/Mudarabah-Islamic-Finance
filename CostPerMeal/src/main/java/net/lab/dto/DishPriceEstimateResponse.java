package net.lab.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for dish price estimation containing comprehensive pricing information.
 */
@Data
@NoArgsConstructor
public class DishPriceEstimateResponse {
    private String dishName;
    private List<IngredientPriceDetail> ingredientDetails;
    private Double totalPrice;
    private String totalPriceText;
    private String estimatedTotalPrice;
    private String accuracyAssessment;
    private String summary;
    private Integer totalIngredientsFound;
    private Integer totalIngredientsSearched;
    private String searchResultsRatio;
    private Double averagePricePerGram;

    /**
     * Primary constructor with all essential fields.
     */
    public DishPriceEstimateResponse(String dishName, List<IngredientPriceDetail> ingredientDetails,
                                     Double totalPrice, String totalPriceText, String estimatedTotalPrice,
                                     String accuracyAssessment, Integer totalIngredientsSearched) {
        this.dishName = dishName;
        this.ingredientDetails = ingredientDetails;
        this.totalPrice = totalPrice;
        this.totalPriceText = totalPriceText;
        this.estimatedTotalPrice = estimatedTotalPrice;
        this.accuracyAssessment = accuracyAssessment;
        this.totalIngredientsFound = ingredientDetails.size();
        this.totalIngredientsSearched = totalIngredientsSearched;
        this.searchResultsRatio = totalIngredientsFound + "/" + totalIngredientsSearched;

        calculateSummaryStatistics();
    }

    /**
     * Calculate summary statistics and generate summary text.
     */
    private void calculateSummaryStatistics() {
        if (ingredientDetails == null || ingredientDetails.isEmpty()) {
            this.summary = "No ingredient pricing information found.";
            return;
        }

        calculateAveragePricePerGram();
        generateSummaryText();
    }

    /**
     * Calculate average price per gram for weight-based items.
     */
    private void calculateAveragePricePerGram() {
        List<IngredientPriceDetail> weightBasedItems = ingredientDetails.stream()
                .filter(detail -> detail.getPricePerGram() != null)
                .collect(Collectors.toList());

        if (!weightBasedItems.isEmpty()) {
            this.averagePricePerGram = weightBasedItems.stream()
                    .mapToDouble(IngredientPriceDetail::getPricePerGram)
                    .average()
                    .orElse(0.0);
        }
    }

    /**
     * Generate summary text based on calculation results.
     */
    private void generateSummaryText() {
        StringBuilder summaryBuilder = new StringBuilder();
        summaryBuilder.append("Found pricing for ").append(searchResultsRatio).append(" ingredients. ");

        if (totalPrice != null && totalPrice > 0) {
            summaryBuilder.append("Total cost: ").append(totalPriceText).append(". ");
        }

        if (averagePricePerGram != null) {
            summaryBuilder.append("Avg cost: Rp ").append(String.format("%.2f", averagePricePerGram)).append("/gram.");
        }

        this.summary = summaryBuilder.toString();
    }

    /**
     * Get formatted ingredient summary for display.
     */
    public String getIngredientSummary() {
        if (ingredientDetails == null || ingredientDetails.isEmpty()) {
            return "No ingredients found.";
        }

        return ingredientDetails.stream()
                .map(this::formatIngredientLine)
                .collect(Collectors.joining("\n"));
    }

    /**
     * Format a single ingredient line for summary.
     */
    private String formatIngredientLine(IngredientPriceDetail detail) {
        StringBuilder sb = new StringBuilder();
        sb.append(detail.getIngredientName()).append(": ");
        sb.append(detail.getFormattedPrice());

        if (detail.getPricePerGramText() != null) {
            sb.append(" (").append(detail.getPricePerGramText()).append(")");
        }

        if (detail.getQuantity() != null) {
            sb.append(" - ").append(detail.getQuantity());
        }

        return sb.toString();
    }

    /**
     * Check if the price calculation was successful.
     */
    public boolean isSuccessful() {
        return totalPrice != null && totalPrice > 0 && totalIngredientsFound > 0;
    }
}
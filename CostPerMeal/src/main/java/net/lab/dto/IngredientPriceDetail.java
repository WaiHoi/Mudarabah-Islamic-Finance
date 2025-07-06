package net.lab.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detailed information about an ingredient's pricing and product details.
 */
@Data
@NoArgsConstructor
public class IngredientPriceDetail {
    // Basic product information
    private String ingredientName;
    private Double foundPrice;
    private String productName;
    private String shopName;
    private String shopCity;

    // Quantity information
    private String quantity;
    private Double quantityAmount;
    private String quantityUnit;
    private Double gramEquivalent;
    private Double pricePerGram;
    private String pricePerGramText;
    private Boolean isWeightBased;

    // Additional product details
    private String description;
    private Double rating;
    private Integer soldCount;
    private String url;

    /**
     * Constructor for basic ingredient detail.
     */
    public IngredientPriceDetail(String ingredientName, Double foundPrice, String productName, String shopName) {
        this.ingredientName = ingredientName;
        this.foundPrice = foundPrice;
        this.productName = productName;
        this.shopName = shopName;
    }

    /**
     * Get formatted price text for display.
     */
    public String getFormattedPrice() {
        if (foundPrice != null) {
            return "Rp " + String.format("%,.0f", foundPrice);
        }
        return "Price not available";
    }

    /**
     * Get best value information string.
     */
    public String getBestValueInfo() {
        StringBuilder info = new StringBuilder();

        if (pricePerGram != null) {
            info.append("Best value: ").append(pricePerGramText);
        } else if (quantity != null) {
            info.append("Package: ").append(quantity);
        }

        appendRatingInfo(info);
        appendSoldInfo(info);

        return info.toString();
    }

    /**
     * Append rating information to info string.
     */
    private void appendRatingInfo(StringBuilder info) {
        if (rating != null && rating > 0) {
            if (info.length() > 0) info.append(" | ");
            info.append("Rating: ").append(String.format("%.1f", rating)).append("/5");
        }
    }

    /**
     * Append sold count information to info string.
     */
    private void appendSoldInfo(StringBuilder info) {
        if (soldCount != null && soldCount > 0) {
            if (info.length() > 0) info.append(" | ");
            info.append("Sold: ").append(soldCount);
        }
    }
}
package net.lab.products.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents quantity information for a product including weight conversions.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductQuantity {
    private Double amount;
    private String unit;
    private String originalText;
    private Double gramEquivalent;

    /**
     * Constructor for unparseable quantities.
     */
    public ProductQuantity(String originalText) {
        this.originalText = originalText;
        this.amount = null;
        this.unit = "unknown";
        this.gramEquivalent = null;
    }

    /**
     * Check if this quantity can be compared in grams.
     */
    public boolean isWeightBased() {
        return gramEquivalent != null && gramEquivalent > 0;
    }

    /**
     * Get formatted display text for the quantity.
     */
    public String getDisplayText() {
        if (amount != null && unit != null) {
            return amount + " " + unit;
        }
        return originalText != null ? originalText : "Unknown quantity";
    }
}
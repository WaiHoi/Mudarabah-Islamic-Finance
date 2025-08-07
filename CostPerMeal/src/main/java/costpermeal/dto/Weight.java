package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Data Transfer Object representing weight and pricing information for a product.
 *
 * This class encapsulates weight-related data extracted from product listings,
 * including the original text description, parsed weight values, and calculated
 * pricing metrics. It handles the complex task of interpreting various weight
 * formats and converting them to standardized measurements for cost calculations.
 *
 * Key Components:
 * - Original text as found in product listings
 * - Parsed and standardized weight measurements
 * - Confidence level in the parsing accuracy
 * - Calculated price per gram for cost comparisons
 *
 * The pricePerGram field is crucial for the cost calculation system, as it
 * enables comparison of products with different package sizes and pricing
 * structures on a standardized per-gram basis.
 *
 * @JsonIgnoreProperties annotation provides resilience against varying
 * data formats from different product sources.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Weight {
    private String originalText;
    private String unit;
    private int confidence;
    private double pricePerGram;
    private double grams;

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public double getPricePerGram() {
        return pricePerGram;
    }

    public void setPricePerGram(double pricePerGram) {
        this.pricePerGram = pricePerGram;
    }

    public double getGrams() {
        return grams;
    }

    public void setGrams(double grams) {
        this.grams = grams;
    }
}
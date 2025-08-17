// Weight.java
package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents weight and pricing information extracted from product listings.
 */
@Schema(description = "Weight information with calculated price per gram")
@JsonIgnoreProperties(ignoreUnknown = true)
public class Weight {

    @Schema(description = "Original weight text from product listing", example = "500g")
    private String originalText;

    @Schema(description = "Weight unit", example = "g")
    private String unit;

    @Schema(description = "Confidence level in weight parsing", example = "95")
    private int confidence;

    @Schema(description = "Calculated price per gram", example = "10.0")
    private double pricePerGram;

    @Schema(description = "Weight in grams", example = "500.0")
    private double grams;

    // Getters and setters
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
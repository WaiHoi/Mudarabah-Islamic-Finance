package net.lab.service;

import net.lab.products.dto.ProductQuantity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for parsing quantity information from product names.
 * Extracts weight, volume, and piece quantities and calculates gram equivalents.
 */
@Service
public class QuantityParsingService {

    private static final Logger logger = LoggerFactory.getLogger(QuantityParsingService.class);

    // Regex patterns for different quantity types
    private static final Pattern WEIGHT_PATTERN = Pattern.compile(
            "(?i)\\b(\\d+(?:[.,]\\d+)?)\\s*(kg|kilogram|g|gram|gr)\\b"
    );

    private static final Pattern VOLUME_PATTERN = Pattern.compile(
            "(?i)\\b(\\d+(?:[.,]\\d+)?)\\s*(l|liter|litre|ml|mili)\\b"
    );

    private static final Pattern PIECE_PATTERN = Pattern.compile(
            "(?i)\\b(\\d+(?:[.,]\\d+)?)\\s*(pcs|piece|pieces|buah|butir|biji)\\b"
    );

    // Conversion constants
    private static final double KG_TO_GRAMS = 1000.0;
    private static final double MINIMAL_VALID_AMOUNT = 0.1;

    /**
     * Parse quantity information from product name.
     * Prioritizes weight-based quantities for better price per gram calculation.
     *
     * @param productName the product name to parse
     * @return ProductQuantity object with parsed information
     */
    public ProductQuantity parseQuantityFromName(String productName) {
        if (isInvalidInput(productName)) {
            return new ProductQuantity(productName);
        }

        // Priority order: weight -> volume -> pieces
        ProductQuantity quantity = parseWeightQuantity(productName);
        if (isValidQuantity(quantity)) {
            return quantity;
        }

        quantity = parseVolumeQuantity(productName);
        if (isValidQuantity(quantity)) {
            return quantity;
        }

        quantity = parsePieceQuantity(productName);
        if (isValidQuantity(quantity)) {
            return quantity;
        }

        return new ProductQuantity(productName);
    }

    /**
     * Calculate price per gram for weight-based quantities.
     *
     * @param price the total price of the product
     * @param quantity the quantity information
     * @return price per gram, or null if not calculable
     */
    public Double calculatePricePerGram(double price, ProductQuantity quantity) {
        if (!isValidForPriceCalculation(price, quantity)) {
            return null;
        }

        double gramEquivalent = quantity.getGramEquivalent();
        return price / gramEquivalent;
    }

    // ==================== PRIVATE PARSING METHODS ====================

    /**
     * Parse weight-based quantities (kg, g, gram).
     */
    private ProductQuantity parseWeightQuantity(String productName) {
        Matcher matcher = WEIGHT_PATTERN.matcher(productName);
        if (!matcher.find()) {
            return null;
        }

        try {
            double amount = parseAmount(matcher.group(1));
            String unit = normalizeWeightUnit(matcher.group(2));
            double gramEquivalent = convertToGrams(amount, unit);

            return createWeightQuantity(amount, unit, matcher.group(0), gramEquivalent);

        } catch (NumberFormatException e) {
            logger.warn("Failed to parse weight quantity from: {}", matcher.group(0));
            return null;
        }
    }

    /**
     * Parse volume-based quantities (l, ml, liter).
     */
    private ProductQuantity parseVolumeQuantity(String productName) {
        Matcher matcher = VOLUME_PATTERN.matcher(productName);
        if (!matcher.find()) {
            return null;
        }

        try {
            double amount = parseAmount(matcher.group(1));
            String unit = normalizeVolumeUnit(matcher.group(2));

            return createVolumeQuantity(amount, unit, matcher.group(0));

        } catch (NumberFormatException e) {
            logger.warn("Failed to parse volume quantity from: {}", matcher.group(0));
            return null;
        }
    }

    /**
     * Parse piece-based quantities (pcs, piece, buah).
     */
    private ProductQuantity parsePieceQuantity(String productName) {
        Matcher matcher = PIECE_PATTERN.matcher(productName);
        if (!matcher.find()) {
            return null;
        }

        try {
            double amount = parseAmount(matcher.group(1));
            String unit = normalizePieceUnit(matcher.group(2));

            return createPieceQuantity(amount, unit, matcher.group(0));

        } catch (NumberFormatException e) {
            logger.warn("Failed to parse piece quantity from: {}", matcher.group(0));
            return null;
        }
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Parse amount string, handling comma as decimal separator.
     */
    private double parseAmount(String amountStr) {
        return Double.parseDouble(amountStr.replace(",", "."));
    }

    /**
     * Convert weight amounts to grams.
     */
    private double convertToGrams(double amount, String unit) {
        switch (unit.toLowerCase()) {
            case "kg":
            case "kilogram":
                return amount * KG_TO_GRAMS;
            case "g":
            case "gram":
            case "gr":
                return amount;
            default:
                return amount;
        }
    }

    /**
     * Normalize weight unit names.
     */
    private String normalizeWeightUnit(String unit) {
        String normalized = unit.toLowerCase();
        switch (normalized) {
            case "kilogram":
                return "kg";
            case "gram":
            case "gr":
                return "g";
            default:
                return normalized;
        }
    }

    /**
     * Normalize volume unit names.
     */
    private String normalizeVolumeUnit(String unit) {
        String normalized = unit.toLowerCase();
        switch (normalized) {
            case "liter":
            case "litre":
                return "l";
            case "mili":
                return "ml";
            default:
                return normalized;
        }
    }

    /**
     * Normalize piece unit names.
     */
    private String normalizePieceUnit(String unit) {
        String normalized = unit.toLowerCase();
        switch (normalized) {
            case "pieces":
                return "piece";
            case "pcs":
                return "piece";
            case "butir":
            case "biji":
            case "buah":
                return "piece";
            default:
                return normalized;
        }
    }

    // ==================== QUANTITY CREATION METHODS ====================

    /**
     * Create weight-based quantity object.
     */
    private ProductQuantity createWeightQuantity(double amount, String unit, String originalText, double gramEquivalent) {
        ProductQuantity quantity = new ProductQuantity();
        quantity.setAmount(amount);
        quantity.setUnit(unit);
        quantity.setOriginalText(originalText);
        quantity.setGramEquivalent(gramEquivalent);
        return quantity;
    }

    /**
     * Create volume-based quantity object.
     */
    private ProductQuantity createVolumeQuantity(double amount, String unit, String originalText) {
        ProductQuantity quantity = new ProductQuantity();
        quantity.setAmount(amount);
        quantity.setUnit(unit);
        quantity.setOriginalText(originalText);
        quantity.setGramEquivalent(null); // Volume cannot be converted to grams
        return quantity;
    }

    /**
     * Create piece-based quantity object.
     */
    private ProductQuantity createPieceQuantity(double amount, String unit, String originalText) {
        ProductQuantity quantity = new ProductQuantity();
        quantity.setAmount(amount);
        quantity.setUnit(unit);
        quantity.setOriginalText(originalText);
        quantity.setGramEquivalent(null); // Pieces cannot be converted to grams without knowing item weight
        return quantity;
    }

    // ==================== VALIDATION METHODS ====================

    /**
     * Check if input is invalid.
     */
    private boolean isInvalidInput(String productName) {
        return productName == null || productName.trim().isEmpty();
    }

    /**
     * Check if quantity is valid and usable.
     */
    private boolean isValidQuantity(ProductQuantity quantity) {
        return quantity != null &&
                quantity.getAmount() != null &&
                quantity.getAmount() >= MINIMAL_VALID_AMOUNT;
    }

    /**
     * Check if price calculation is possible.
     */
    private boolean isValidForPriceCalculation(double price, ProductQuantity quantity) {
        return price > 0 &&
                quantity != null &&
                quantity.isWeightBased() &&
                quantity.getGramEquivalent() != null &&
                quantity.getGramEquivalent() > 0;
    }
}
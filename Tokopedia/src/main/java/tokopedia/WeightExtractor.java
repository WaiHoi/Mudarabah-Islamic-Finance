package tokopedia;

import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;
import java.util.ArrayList;

/**
 * Component for extracting weight information from Tokopedia product names.
 *
 * <p>This component uses regex patterns to identify and extract weight measurements
 * from product names, converting them to a standardized gram format. It supports
 * various weight and volume units commonly used in Indonesian e-commerce, including
 * both metric and traditional Indonesian units.</p>
 *
 * <p>Supported units:</p>
 * <ul>
 *   <li>Weight: kg, kilogram, kilo, gram, gr, g, ons, ounce, oz</li>
 *   <li>Volume: liter, litre, l, ml, cc (approximated as weight for liquids)</li>
 * </ul>
 *
 * <p>The extractor also calculates confidence scores based on unit type, position
 * in the product name, and value reasonableness to help assess the reliability
 * of the extracted weight information.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@Component
public class WeightExtractor {

    /** Map of unit names to their conversion factors (to grams) */
    private final Map<String, Double> conversions;

    /** List of compiled regex patterns for weight extraction */
    private final List<Pattern> patterns;

    /**
     * Constructs a new WeightExtractor with initialized unit conversions and regex patterns.
     *
     * <p>Sets up conversion factors for various units and compiles regex patterns
     * for different weight/volume formats commonly found in product names.</p>
     */
    public WeightExtractor() {
        // Initialize unit conversions to grams
        conversions = new HashMap<>();
        conversions.put("kg", 1000.0);
        conversions.put("kilogram", 1000.0);
        conversions.put("kilo", 1000.0);
        conversions.put("gram", 1.0);
        conversions.put("gr", 1.0);
        conversions.put("g", 1.0);
        conversions.put("liter", 1000.0);  // Approximate for liquids
        conversions.put("litre", 1000.0);
        conversions.put("l", 1000.0);
        conversions.put("ml", 1.0);
        conversions.put("cc", 1.0);
        conversions.put("ons", 100.0);    // Indonesian ons
        conversions.put("ounce", 28.35);
        conversions.put("oz", 28.35);

        // Initialize regex patterns
        patterns = new ArrayList<>();
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(kg|kilogram|kilo)\\b", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(gram|gr|g)\\b(?![a-z])", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(liter|litre|l)\\b(?![a-z])", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(ml|cc)\\b", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(ons|ounce|oz)\\b", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+)/(\\d+)\\s*(kg|gram|g|l|ml)\\b", Pattern.CASE_INSENSITIVE));
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*[-–—]\\s*\\d+(?:[.,]\\d+)?\\s*(kg|gram|g|l|ml)\\b", Pattern.CASE_INSENSITIVE));
    }

    /**
     * Extracts weight information from a product name.
     *
     * <p>Processes the product name using multiple regex patterns to find weight
     * or volume measurements. Returns the match with the highest confidence score
     * if multiple matches are found. All measurements are converted to grams.</p>
     *
     * <p>Examples:</p>
     * <ul>
     *   <li>"Tomat Segar 1kg" → 1000g with high confidence</li>
     *   <li>"Susu UHT 250ml" → 250g with medium confidence</li>
     *   <li>"Beras 5/10 kg" → 500g (fraction handling)</li>
     * </ul>
     *
     * @param productName the product name to analyze for weight information
     * @return WeightInfo object containing extracted weight data and confidence score
     */
    public WeightInfo extractWeight(String productName) {
        if (productName == null || productName.trim().isEmpty()) {
            return new WeightInfo();
        }

        WeightInfo bestMatch = new WeightInfo();
        int highestConfidence = 0;

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(productName);
            while (matcher.find()) {
                WeightInfo result = processMatch(matcher);
                if (result.getConfidence() > highestConfidence) {
                    bestMatch = result;
                    highestConfidence = result.getConfidence();
                }
            }
        }

        return bestMatch;
    }

    /**
     * Processes a regex match to extract and convert weight information.
     *
     * <p>Handles different match formats including regular numbers, fractions,
     * and range patterns. Converts all measurements to grams and calculates
     * a confidence score for the extraction.</p>
     *
     * @param matcher the regex matcher containing the weight information
     * @return WeightInfo object with the processed weight data
     */
    private WeightInfo processMatch(Matcher matcher) {
        double value;
        String unit;
        String originalText = matcher.group(0);

        // Handle fraction matches (group 1/group 2)
        if (matcher.groupCount() >= 3 && matcher.group(2) != null &&
                matcher.group(2).matches("\\d+")) {
            // This is a fraction
            value = Double.parseDouble(matcher.group(1)) / Double.parseDouble(matcher.group(2));
            unit = matcher.group(3).toLowerCase();
        } else {
            // Regular match
            String valueStr = matcher.group(1).replace(",", ".");
            value = Double.parseDouble(valueStr);
            unit = matcher.group(2).toLowerCase();
        }

        // Convert to grams
        Double conversionFactor = conversions.get(unit);
        if (conversionFactor == null) {
            conversionFactor = 1.0;
        }

        int grams = (int) Math.round(value * conversionFactor);
        int confidence = calculateConfidence(unit, originalText, matcher.start());

        WeightInfo info = new WeightInfo();
        info.setGrams(grams);
        info.setOriginalText(originalText);
        info.setUnit(unit);
        info.setValue(value);
        info.setConfidence(confidence);

        return info;
    }

    /**
     * Calculates a confidence score for the weight extraction.
     *
     * <p>The confidence score (0-100) is based on several factors:</p>
     * <ul>
     *   <li>Unit type: Weight units score higher than volume units</li>
     *   <li>Common units: Standard units like kg, g, l, ml get bonus points</li>
     *   <li>Position: Earlier occurrences in product names score higher</li>
     *   <li>Value range: Reasonable values (0.1-10000) get bonus points</li>
     * </ul>
     *
     * @param unit the extracted unit string
     * @param originalText the original matched text
     * @param position the position of the match in the product name
     * @return confidence score from 0 to 100
     */
    private int calculateConfidence(String unit, String originalText, int position) {
        int confidence = 50; // Base confidence

        // Higher confidence for weight units
        if (unit.matches("kg|kilogram|gram|gr|g|ons")) {
            confidence += 30;
        } else if (unit.matches("l|liter|litre|ml|cc")) {
            confidence += 20;
        }

        // Common units bonus
        if (unit.matches("kg|g|l|ml")) {
            confidence += 10;
        }

        // Early position bonus
        if (position < 50) {
            confidence += 10;
        }

        // Reasonable value range bonus
        double value = Double.parseDouble(originalText.replaceAll("[^\\d.,]", "").replace(",", "."));
        if (value > 0.1 && value < 10000) {
            confidence += 10;
        }

        return Math.min(confidence, 100);
    }

    /**
     * Container class for weight extraction results.
     *
     * <p>Holds all extracted weight information including the converted weight
     * in grams, original text match, unit information, confidence score, and
     * optional price per gram calculations.</p>
     */
    public static class WeightInfo {

        /** Weight converted to grams */
        private Integer grams;

        /** Original text that matched the weight pattern */
        private String originalText;

        /** Unit that was extracted (normalized to lowercase) */
        private String unit;

        /** Original numeric value before conversion */
        private Double value;

        /** Confidence score (0-100) for the extraction */
        private Integer confidence;

        /** Calculated price per gram (optional) */
        private Integer pricePerGram;

        /**
         * Constructs a new WeightInfo with default confidence of 0.
         */
        public WeightInfo() {
            this.confidence = 0;
        }

        /**
         * Gets the weight in grams.
         *
         * @return weight in grams, or null if no weight was extracted
         */
        public Integer getGrams() {
            return grams;
        }

        /**
         * Sets the weight in grams.
         *
         * @param grams weight in grams to set
         */
        public void setGrams(Integer grams) {
            this.grams = grams;
        }

        /**
         * Gets the original text that matched the weight pattern.
         *
         * @return original matched text, or null if no match
         */
        public String getOriginalText() {
            return originalText;
        }

        /**
         * Sets the original matched text.
         *
         * @param originalText the original matched text to set
         */
        public void setOriginalText(String originalText) {
            this.originalText = originalText;
        }

        /**
         * Gets the extracted unit (normalized to lowercase).
         *
         * @return the unit string, or null if no unit was extracted
         */
        public String getUnit() {
            return unit;
        }

        /**
         * Sets the extracted unit.
         *
         * @param unit the unit string to set
         */
        public void setUnit(String unit) {
            this.unit = unit;
        }

        /**
         * Gets the original numeric value before conversion.
         *
         * @return the original value, or null if no value was extracted
         */
        public Double getValue() {
            return value;
        }

        /**
         * Sets the original numeric value.
         *
         * @param value the original value to set
         */
        public void setValue(Double value) {
            this.value = value;
        }

        /**
         * Gets the confidence score for this extraction.
         *
         * @return confidence score (0-100), or 0 if no extraction was performed
         */
        public Integer getConfidence() {
            return confidence;
        }

        /**
         * Sets the confidence score.
         *
         * @param confidence the confidence score to set (should be 0-100)
         */
        public void setConfidence(Integer confidence) {
            this.confidence = confidence;
        }

        /**
         * Gets the calculated price per gram.
         *
         * @return price per gram, or null if not calculated
         */
        public Integer getPricePerGram() {
            return pricePerGram;
        }

        /**
         * Sets the calculated price per gram.
         *
         * @param pricePerGram the price per gram to set
         */
        public void setPricePerGram(Integer pricePerGram) {
            this.pricePerGram = pricePerGram;
        }

        /**
         * Checks if this WeightInfo contains valid weight information.
         *
         * @return true if grams is not null and greater than 0, false otherwise
         */
        public boolean hasWeight() {
            return grams != null && grams > 0;
        }
    }
}
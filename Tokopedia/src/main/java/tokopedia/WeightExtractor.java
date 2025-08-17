package tokopedia;

import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;
import java.util.ArrayList;

// Component for extracting weight information from Tokopedia product names
@Component
public class WeightExtractor {

    private final Map<String, Double> conversions; // Map of unit names to their conversion factors (to grams)
    private final List<Pattern> patterns; // List of compiled regex patterns for weight extraction

    // Constructs a new WeightExtractor with initialized unit conversions and regex patterns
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
        patterns.add(Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*[-—–]\\s*\\d+(?:[.,]\\d+)?\\s*(kg|gram|g|l|ml)\\b", Pattern.CASE_INSENSITIVE));
    }

    // Extracts weight information from a product name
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

    // Processes a regex match to extract and convert weight information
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

    // Calculates a confidence score for the weight extraction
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

    // Container class for weight extraction results
    public static class WeightInfo {

        private Integer grams; // Weight converted to grams
        private String originalText; // Original text that matched the weight pattern
        private String unit; // Unit that was extracted (normalized to lowercase)
        private Double value; // Original numeric value before conversion
        private Integer confidence; // Confidence score (0-100) for the extraction
        private Integer pricePerGram; // Calculated price per gram (optional)

        // Constructs a new WeightInfo with default confidence of 0
        public WeightInfo() {
            this.confidence = 0;
        }

        public Integer getGrams() {
            return grams;
        }

        public void setGrams(Integer grams) {
            this.grams = grams;
        }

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

        public Double getValue() {
            return value;
        }

        public void setValue(Double value) {
            this.value = value;
        }

        public Integer getConfidence() {
            return confidence;
        }

        public void setConfidence(Integer confidence) {
            this.confidence = confidence;
        }

        public Integer getPricePerGram() {
            return pricePerGram;
        }

        public void setPricePerGram(Integer pricePerGram) {
            this.pricePerGram = pricePerGram;
        }

        // Checks if this WeightInfo contains valid weight information
        public boolean hasWeight() {
            return grams != null && grams > 0;
        }
    }
}
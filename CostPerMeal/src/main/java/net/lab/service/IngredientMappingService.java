package net.lab.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Service for mapping ingredient names to appropriate search terms.
 * Handles Indonesian translations and ingredient name variations.
 */
@Service
public class IngredientMappingService {

    private static final Logger logger = LoggerFactory.getLogger(IngredientMappingService.class);

    // Ingredient mapping categories
    private static final Map<String, List<String>> INGREDIENT_MAPPINGS = createIngredientMappings();

    // Patterns for cleaning ingredient names
    private static final Pattern QUANTITY_PATTERN = Pattern.compile(
            "\\d+(?:[.,]\\d+)?\\s*(?:g|gram|kg|kilogram|ml|l|liter|tbsp|tsp|cup|piece|pcs|clove|cloves)\\b"
    );

    private static final Pattern DESCRIPTIVE_WORDS_PATTERN = Pattern.compile(
            "\\b(?:medium|small|large|fresh|dried|minced|chopped|sliced|diced|finely|thinly|to taste|optional)\\b"
    );

    private static final Pattern MEASUREMENT_NUMBERS_PATTERN = Pattern.compile("\\b\\d+\\b");
    private static final Pattern PARENTHETICAL_CONTENT_PATTERN = Pattern.compile("\\([^)]*\\)");
    private static final Pattern PUNCTUATION_PATTERN = Pattern.compile("[,\\.]");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    /**
     * Get search terms for an ingredient, including Indonesian translations and variations.
     *
     * @param ingredient the ingredient name to map
     * @return list of search terms for the ingredient
     */
    // Enhanced IngredientMappingService.java

    public List<String> getSearchTermsForIngredient(String ingredient) {
        if (ingredient == null || ingredient.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String cleanedIngredient = ingredient.toLowerCase().trim();

        // 🆕 Check for specific multi-word mappings FIRST (before simplification)
        List<String> specificMappings = findSpecificMappings(cleanedIngredient);
        if (!specificMappings.isEmpty()) {
            logger.debug("🎯 SPECIFIC MAPPING: '{}' → {}", ingredient, specificMappings);
            return specificMappings;
        }

        // Then try general mappings
        String simplified = extractSimpleIngredientName(ingredient);
        if (simplified == null) {
            return Collections.emptyList();
        }

        List<String> mappedTerms = findMappedTerms(simplified);
        if (!mappedTerms.isEmpty()) {
            logger.debug("🔗 GENERAL MAPPING: '{}' → {}", ingredient, mappedTerms);
            return mappedTerms;
        }

        logger.debug("🔍 DIRECT SEARCH: '{}' → [{}]", ingredient, simplified);
        return Collections.singletonList(simplified);
    }

    /**
     * 🆕 Find specific mappings for multi-word ingredients to avoid over-simplification.
     */
    private List<String> findSpecificMappings(String ingredient) {
        // Specific leaf mappings to avoid generic "daun"
        if (ingredient.contains("daun salam")) return Arrays.asList("daun salam");
        if (ingredient.contains("daun jeruk")) return Arrays.asList("daun jeruk", "jeruk purut");
        if (ingredient.contains("daun bawang")) return Arrays.asList("daun bawang", "spring onion");

        // Specific onion mappings to be more precise
        if (ingredient.contains("bawang putih")) return Arrays.asList("bawang putih", "garlic");
        if (ingredient.contains("bawang merah")) return Arrays.asList("bawang merah", "shallot");
        if (ingredient.contains("bawang bombay")) return Arrays.asList("bawang bombay", "onion");

        // Specific chili mappings
        if (ingredient.contains("cabai rawit") || ingredient.contains("cabe rawit"))
            return Arrays.asList("cabai rawit", "cabe rawit");
        if (ingredient.contains("cabai merah") || ingredient.contains("cabe merah"))
            return Arrays.asList("cabai merah", "cabe merah");

        // Specific sugar mappings
        if (ingredient.contains("gula merah")) return Arrays.asList("gula merah", "gula jawa");
        if (ingredient.contains("gula pasir")) return Arrays.asList("gula pasir", "gula putih");

        // Specific sauce mappings
        if (ingredient.contains("kecap manis")) return Arrays.asList("kecap manis");
        if (ingredient.contains("kecap asin")) return Arrays.asList("kecap asin");

        // Specific vegetable mappings
        if (ingredient.contains("kangkung")) return Arrays.asList("kangkung");
        if (ingredient.contains("tauge") || ingredient.contains("toge")) return Arrays.asList("tauge", "toge");

        return Collections.emptyList();
    }


    /**
     * 🆕 Check if this is an important compound word that shouldn't be simplified.
     */
    private boolean isImportantCompound(String ingredient) {
        return ingredient.contains("kecap") ||
                ingredient.contains("daun") ||
                ingredient.contains("gula") ||
                ingredient.contains("cabai") ||
                ingredient.contains("cabe") ||
                ingredient.contains("bawang") ||
                ingredient.contains("santan") ||
                ingredient.contains("terasi");
    }

    /**
     * Extract the core ingredient name from a complex ingredient description.
     *
     * @param ingredient the raw ingredient description
     * @return simplified ingredient name
     */
    // In IngredientMappingService.java

    public String extractSimpleIngredientName(String ingredient) {
        if (ingredient == null || ingredient.trim().isEmpty()) {
            return null;
        }

        String cleaned = ingredient.toLowerCase().trim();

        // Early filter for pure numbers
        if (cleaned.matches("^\\d+$")) {
            logger.debug("Filtering out pure number: {}", ingredient);
            return null;
        }

        // 🆕 Keep important compound words intact
        if (isImportantCompound(cleaned)) {
            return cleaned;
        }

        // Apply cleaning patterns for other cases
        cleaned = removeQuantities(cleaned);
        cleaned = removeDescriptiveWords(cleaned);
        cleaned = removeMeasurementNumbers(cleaned);
        cleaned = removeParentheticalContent(cleaned);
        cleaned = removePunctuation(cleaned);
        cleaned = normalizeWhitespace(cleaned);

        // Extract the first meaningful word
        String result = extractMeaningfulWord(cleaned);

        // Return null for invalid results
        if (result.isEmpty() || result.length() < 3 || result.matches("^\\d+$")) {
            logger.debug("Filtering out invalid ingredient: {} → {}", ingredient, result);
            return null;
        }

        logger.debug("Extracted ingredient name: {} → {}", ingredient, result);
        return result;
    }

    /**
     * Categorize an ingredient by type.
     *
     * @param ingredient the ingredient name
     * @return category string (protein, vegetable, carbohydrate, seasoning, other)
     */
    public String getIngredientCategory(String ingredient) {
        if (ingredient == null) return "other";

        String cleaned = ingredient.toLowerCase();

        if (isProtein(cleaned)) return "protein";
        if (isVegetable(cleaned)) return "vegetable";
        if (isCarbohydrate(cleaned)) return "carbohydrate";
        if (isSeasoning(cleaned)) return "seasoning";

        return "other";
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Find mapped terms for a cleaned ingredient name.
     */
    private List<String> findMappedTerms(String cleanedIngredient) {
        return INGREDIENT_MAPPINGS.entrySet().stream()
                .filter(entry -> cleanedIngredient.toLowerCase().contains(entry.getKey().toLowerCase()))
                .findFirst()
                .map(Map.Entry::getValue)
                .orElse(Collections.emptyList());
    }

    /**
     * Remove quantity measurements from ingredient text.
     */
    private String removeQuantities(String text) {
        return QUANTITY_PATTERN.matcher(text).replaceAll("");
    }

    /**
     * Remove descriptive adjectives and cooking terms.
     */
    private String removeDescriptiveWords(String text) {
        return DESCRIPTIVE_WORDS_PATTERN.matcher(text).replaceAll("");
    }

    /**
     * Remove standalone numbers (measurements).
     */
    private String removeMeasurementNumbers(String text) {
        return MEASUREMENT_NUMBERS_PATTERN.matcher(text).replaceAll("");
    }

    /**
     * Remove content in parentheses.
     */
    private String removeParentheticalContent(String text) {
        return PARENTHETICAL_CONTENT_PATTERN.matcher(text).replaceAll("");
    }

    /**
     * Remove punctuation marks.
     */
    private String removePunctuation(String text) {
        return PUNCTUATION_PATTERN.matcher(text).replaceAll("");
    }

    /**
     * Normalize whitespace to single spaces and trim.
     */
    private String normalizeWhitespace(String text) {
        return WHITESPACE_PATTERN.matcher(text).replaceAll(" ").trim();
    }

    /**
     * Extract the first meaningful word from cleaned text.
     */
    private String extractMeaningfulWord(String cleaned) {
        String[] words = cleaned.split("\\s+");

        for (String word : words) {
            if (isMeaningfulWord(word)) {
                return word;
            }
        }

        return cleaned;
    }

    /**
     * Check if a word is meaningful (not too short, not numeric).
     */
    private boolean isMeaningfulWord(String word) {
        return word.length() > 2 && !word.matches("\\d+");
    }

    // ==================== CATEGORY CLASSIFICATION ====================

    /**
     * Check if ingredient is a protein.
     */
    private boolean isProtein(String ingredient) {
        return containsAny(ingredient, "daging", "beef", "chicken", "ayam", "fish", "ikan", "egg", "telur");
    }

    /**
     * Check if ingredient is a vegetable.
     */
    private boolean isVegetable(String ingredient) {
        return containsAny(ingredient, "bawang", "onion", "cabai", "chili", "tomat", "tomato");
    }

    /**
     * Check if ingredient is a carbohydrate.
     */
    private boolean isCarbohydrate(String ingredient) {
        return containsAny(ingredient, "beras", "rice", "mie", "noodle");
    }

    /**
     * Check if ingredient is a seasoning.
     */
    private boolean isSeasoning(String ingredient) {
        return containsAny(ingredient, "minyak", "oil", "garam", "salt", "kecap", "soy");
    }

    /**
     * Check if text contains any of the specified keywords.
     */
    private boolean containsAny(String text, String... keywords) {
        return Arrays.stream(keywords).anyMatch(text::contains);
    }

    // ==================== STATIC MAPPINGS ====================

    /**
     * Create the ingredient mappings for Indonesian cuisine.
     */
    private static Map<String, List<String>> createIngredientMappings() {
        Map<String, List<String>> mappings = new HashMap<>();

        // Grains and starches
        mappings.put("rice", Arrays.asList("beras", "rice", "nasi"));
        mappings.put("noodle", Arrays.asList("mie", "noodle", "pasta"));
        mappings.put("flour", Arrays.asList("tepung", "flour"));

        // Proteins
        mappings.put("beef", Arrays.asList("daging sapi", "beef", "sapi"));
        mappings.put("chicken", Arrays.asList("daging ayam", "chicken", "ayam"));
        mappings.put("fish", Arrays.asList("ikan", "fish"));
        mappings.put("egg", Arrays.asList("telur", "egg"));
        mappings.put("tofu", Arrays.asList("tahu", "tofu"));
        mappings.put("tempeh", Arrays.asList("tempe", "tempeh"));

        // Common vegetables
        mappings.put("onion", Arrays.asList("bawang merah", "onion", "bawang"));
        mappings.put("garlic", Arrays.asList("bawang putih", "garlic"));
        mappings.put("chili", Arrays.asList("cabai", "chili", "cabe"));
        mappings.put("tomato", Arrays.asList("tomat", "tomato"));
        mappings.put("carrot", Arrays.asList("wortel", "carrot"));
        mappings.put("potato", Arrays.asList("kentang", "potato"));
        mappings.put("spring onion", Arrays.asList("daun bawang", "spring onion"));

        // Herbs and aromatics
        mappings.put("ginger", Arrays.asList("jahe", "ginger"));
        mappings.put("galangal", Arrays.asList("lengkuas", "galangal"));
        mappings.put("lemongrass", Arrays.asList("serai", "lemongrass"));

        // Condiments and seasonings
        mappings.put("oil", Arrays.asList("minyak goreng", "cooking oil", "minyak"));
        mappings.put("salt", Arrays.asList("garam", "salt"));
        mappings.put("sugar", Arrays.asList("gula", "sugar"));
        mappings.put("soy sauce", Arrays.asList("kecap asin", "soy sauce"));
        mappings.put("sweet soy sauce", Arrays.asList("kecap manis", "sweet soy sauce"));
        mappings.put("coconut milk", Arrays.asList("santan", "coconut milk"));
        mappings.put("palm sugar", Arrays.asList("gula merah", "palm sugar"));
        mappings.put("tamarind", Arrays.asList("asam jawa", "tamarind"));

        // Spices
        mappings.put("turmeric", Arrays.asList("kunyit", "turmeric"));
        mappings.put("coriander", Arrays.asList("ketumbar", "coriander"));
        mappings.put("cumin", Arrays.asList("jinten", "cumin"));
        mappings.put("candlenut", Arrays.asList("kemiri", "candlenut"));
        mappings.put("bay leaf", Arrays.asList("daun salam", "bay leaf"));
        mappings.put("lime leaf", Arrays.asList("daun jeruk", "lime leaf"));

        return Collections.unmodifiableMap(mappings);
    }
}
package locationanalyzer.util;

import locationanalyzer.dto.GooglePlace;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Utility for classifying Google Places into specific business categories.
 * Provides cuisine, office type, and food establishment classification.
 */
@Component
public class PlaceClassifier {

    /** Cuisine classification mappings based on keywords */
    private static final Map<String, List<String>> CUISINE_KEYWORDS = Map.of(
            "Indonesian", Arrays.asList("warung", "rumah makan", "nasi", "sate", "gado-gado", "rendang", "padang"),
            "Chinese", Arrays.asList("chinese", "dimsum", "bakmi", "kwetiau"),
            "Japanese", Arrays.asList("japanese", "sushi", "ramen", "bento"),
            "Western", Arrays.asList("western", "burger", "pizza", "steak"),
            "Korean", Arrays.asList("korean", "bbq", "kimchi"),
            "Thai", Arrays.asList("thai", "tom yum", "pad thai"),
            "Indian", Arrays.asList("indian", "curry", "biryani")
    );

    /** Keywords for identifying fast food establishments */
    private static final List<String> FAST_FOOD_KEYWORDS = Arrays.asList("kfc", "mcd", "burger", "pizza");

    /**
     * Classifies cuisine type based on place name analysis.
     *
     * @param place Google Place object to classify
     * @return cuisine type or "Mixed/Other" if unclassified
     */
    public String classifyCuisine(GooglePlace place) {
        String name = place.getName() != null ? place.getName().toLowerCase() : "";

        return CUISINE_KEYWORDS.entrySet().stream()
                .filter(entry -> entry.getValue().stream().anyMatch(name::contains))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("Mixed/Other");
    }

    /**
     * Classifies office building type based on name and characteristics.
     *
     * @param place Google Place object to classify
     * @return office type classification
     */
    public String classifyOfficeType(GooglePlace place) {
        String name = place.getName() != null ? place.getName().toLowerCase() : "";

        if (name.contains("headquarters") || name.contains("head office")) {
            return "corporate_headquarters";
        } else if (name.contains("tower") || name.contains("complex")) {
            return "office_complex";
        } else if (name.contains("coworking") || name.contains("shared")) {
            return "coworking_space";
        } else if (name.contains("center") || name.contains("business center")) {
            return "business_center";
        } else {
            return "standard_office";
        }
    }

    /**
     * Classifies food establishment type based on Google Place types and name analysis.
     *
     * @param place Google Place object to classify
     * @return food establishment type classification
     */
    public String classifyFoodEstablishmentType(GooglePlace place) {
        List<String> types = place.getTypes() != null ? place.getTypes() : List.of();
        String name = place.getName() != null ? place.getName().toLowerCase() : "";

        if (types.contains("meal_delivery") || name.contains("catering")) {
            return "catering_delivery";
        } else if (types.contains("restaurant")) {
            return "restaurant";
        } else if (types.contains("cafe") || name.contains("cafe")) {
            return "cafe";
        } else if (FAST_FOOD_KEYWORDS.stream().anyMatch(name::contains)) {
            return "fast_food";
        } else {
            return "food_establishment";
        }
    }
}
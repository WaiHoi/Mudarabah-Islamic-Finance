package net.lab.util;

import net.lab.dto.GooglePlace;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
public class EstablishmentClassifier {

    private static final List<String> FAST_FOOD_INDICATORS = Arrays.asList("kfc", "mcd", "burger", "pizza");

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

    public String classifyFoodEstablishmentType(GooglePlace place) {
        List<String> types = place.getTypes() != null ? place.getTypes() : Collections.emptyList();
        String name = place.getName() != null ? place.getName().toLowerCase() : "";

        if (types.contains("meal_delivery") || name.contains("catering")) {
            return "catering_delivery";
        } else if (types.contains("restaurant")) {
            return "restaurant";
        } else if (types.contains("cafe") || name.contains("cafe")) {
            return "cafe";
        } else if (FAST_FOOD_INDICATORS.stream().anyMatch(name::contains)) {
            return "fast_food";
        } else {
            return "food_establishment";
        }
    }
}

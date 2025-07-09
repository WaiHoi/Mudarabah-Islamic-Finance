package net.lab.util;

import net.lab.dto.GooglePlace;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class CuisineClassifier {

    private static final Map<String, List<String>> CUISINE_MAPPINGS = Map.of(
            "Indonesian", Arrays.asList("warung", "rumah makan", "nasi", "sate", "gado-gado", "rendang", "padang"),
            "Chinese", Arrays.asList("chinese", "dimsum", "bakmi", "kwetiau"),
            "Japanese", Arrays.asList("japanese", "sushi", "ramen", "bento"),
            "Western", Arrays.asList("western", "burger", "pizza", "steak"),
            "Korean", Arrays.asList("korean", "bbq", "kimchi"),
            "Thai", Arrays.asList("thai", "tom yum", "pad thai"),
            "Indian", Arrays.asList("indian", "curry", "biryani")
    );

    public String determineCuisineType(GooglePlace place) {
        String name = place.getName() != null ? place.getName().toLowerCase() : "";

        for (Map.Entry<String, List<String>> entry : CUISINE_MAPPINGS.entrySet()) {
            if (entry.getValue().stream().anyMatch(name::contains)) {
                return entry.getKey();
            }
        }

        return "Mixed/Other";
    }
}


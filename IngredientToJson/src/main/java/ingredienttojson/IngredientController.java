package ingredienttojson;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/ingredientToJson")
public class IngredientController {

    @PostMapping(value = "/parse-ingredients", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, String>>> parseIngredients(@RequestBody IngredientRequest request) {
        try {
            List<Map<String, String>> ingredients = parseIngredientString(request.getIngredientString());
            return ResponseEntity.ok(ingredients);
        } catch (Exception e) {
            // Return error response
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Invalid format: " + e.getMessage());
            return ResponseEntity.badRequest().body(Arrays.asList(errorMap));
        }
    }

    private List<Map<String, String>> parseIngredientString(String ingredientString) {
        List<Map<String, String>> result = new ArrayList<>();

        if (ingredientString == null || ingredientString.trim().isEmpty()) {
            return result;
        }

        // Split by semicolon to get each ingredient pair
        String[] ingredientPairs = ingredientString.split(";");

        for (String pair : ingredientPairs) {
            pair = pair.trim();
            if (pair.isEmpty()) {
                continue; // Skip empty pairs
            }

            // Split by comma to get ingredientName and tokopediaName
            String[] parts = pair.split(",", 2); // Limit to 2 parts in case there are commas in names

            if (parts.length != 2) {
                throw new IllegalArgumentException("Each ingredient pair must have exactly 2 parts separated by comma. Found: " + pair);
            }

            String ingredientName = parts[0].trim();
            String tokopediaName = parts[1].trim();

            if (ingredientName.isEmpty() || tokopediaName.isEmpty()) {
                throw new IllegalArgumentException("Ingredient name and tokopedia name cannot be empty. Found: " + pair);
            }

            // Create map for this ingredient (using LinkedHashMap to preserve order)
            Map<String, String> ingredient = new LinkedHashMap<>();
            ingredient.put("ingredientName", ingredientName);  // First
            ingredient.put("tokopediaName", tokopediaName);    // Second

            result.add(ingredient);
        }

        return result;
    }

    // Alternative GET method for testing with query parameter
    @GetMapping(value = "/parse-ingredients", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, String>>> parseIngredientsGet(@RequestParam String ingredientString) {
        try {
            List<Map<String, String>> ingredients = parseIngredientString(ingredientString);
            return ResponseEntity.ok(ingredients);
        } catch (Exception e) {
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Invalid format: " + e.getMessage());
            return ResponseEntity.badRequest().body(Arrays.asList(errorMap));
        }
    }

    // Request class for POST method
    public static class IngredientRequest {
        private String ingredientString;

        public String getIngredientString() {
            return ingredientString;
        }

        public void setIngredientString(String ingredientString) {
            this.ingredientString = ingredientString;
        }
    }
}
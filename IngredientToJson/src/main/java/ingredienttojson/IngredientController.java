package ingredienttojson;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * REST Controller for parsing ingredient strings into structured JSON format.
 *
 * <p>This controller provides endpoints to parse ingredient strings that contain
 * pairs of ingredient names and their corresponding Tokopedia product names.
 * The input format expects semicolon-separated pairs where each pair contains
 * an ingredient name and Tokopedia name separated by a comma.</p>
 *
 * <p>Input format example:</p>
 * <pre>
 * "beras,Beras Premium;telur,Telur Ayam Fresh;bawang putih,Bawang Putih Kating"
 * </pre>
 *
 * <p>Output format example:</p>
 * <pre>
 * [
 *   {
 *     "ingredientName": "beras",
 *     "tokopediaName": "Beras Premium"
 *   },
 *   {
 *     "ingredientName": "telur",
 *     "tokopediaName": "Telur Ayam Fresh"
 *   }
 * ]
 * </pre>
 *
 * <p>The controller provides both POST and GET endpoints for flexibility
 * in testing and integration scenarios.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@RestController
@RequestMapping("/ingredientToJson")
public class IngredientController {

    /**
     * Parses ingredient string into structured JSON format via POST request.
     *
     * <p>This endpoint accepts a POST request with a JSON body containing
     * the ingredient string to be parsed. The string should contain
     * semicolon-separated ingredient pairs, where each pair has an
     * ingredient name and Tokopedia name separated by a comma.</p>
     *
     * <p>Request body example:</p>
     * <pre>
     * {
     *   "ingredientString": "beras,Beras Premium;telur,Telur Ayam Fresh"
     * }
     * </pre>
     *
     * <p>Success response example:</p>
     * <pre>
     * [
     *   {
     *     "ingredientName": "beras",
     *     "tokopediaName": "Beras Premium"
     *   },
     *   {
     *     "ingredientName": "telur",
     *     "tokopediaName": "Telur Ayam Fresh"
     *   }
     * ]
     * </pre>
     *
     * <p>Error response example:</p>
     * <pre>
     * [
     *   {
     *     "error": "Invalid format: Each ingredient pair must have exactly 2 parts separated by comma. Found: invalid_pair"
     *   }
     * ]
     * </pre>
     *
     * @param request the request object containing the ingredient string to parse
     * @return ResponseEntity containing list of ingredient maps on success,
     *         or error map with bad request status on parsing failure
     * @throws IllegalArgumentException if the ingredient string format is invalid
     */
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

    /**
     * Parses the ingredient string into a structured list of ingredient maps.
     *
     * <p>This method performs the core parsing logic by:
     * 1. Splitting the input string by semicolons to get ingredient pairs
     * 2. Splitting each pair by comma to separate ingredient and Tokopedia names
     * 3. Validating that each pair has exactly two non-empty parts
     * 4. Creating ordered maps to preserve field order in JSON output</p>
     *
     * <p>Input string format: "ingredient1,tokopedia1;ingredient2,tokopedia2"</p>
     *
     * @param ingredientString the semicolon and comma separated ingredient string
     * @return List of maps, each containing "ingredientName" and "tokopediaName" keys
     * @throws IllegalArgumentException if any ingredient pair doesn't have exactly 2 parts,
     *                                  or if ingredient/tokopedia names are empty
     */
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

    /**
     * Alternative GET endpoint for parsing ingredient strings using query parameters.
     *
     * <p>This endpoint provides the same parsing functionality as the POST endpoint
     * but accepts the ingredient string as a query parameter. This is useful for
     * testing purposes and simple integrations where a POST body is not preferred.</p>
     *
     * <p>Usage example:</p>
     * <pre>
     * GET /ingredientToJson/parse-ingredients?ingredientString=beras,Beras%20Premium;telur,Telur%20Ayam
     * </pre>
     *
     * <p>The response format is identical to the POST endpoint.</p>
     *
     * @param ingredientString the semicolon and comma separated ingredient string as query parameter
     * @return ResponseEntity containing list of ingredient maps on success,
     *         or error map with bad request status on parsing failure
     * @throws IllegalArgumentException if the ingredient string format is invalid
     */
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

    /**
     * Data Transfer Object for ingredient parsing POST requests.
     *
     * <p>This class represents the expected JSON structure for POST requests
     * to the ingredient parsing endpoint. It contains a single field for
     * the ingredient string that needs to be parsed.</p>
     *
     * <p>Example JSON structure:</p>
     * <pre>
     * {
     *   "ingredientString": "beras,Beras Premium;telur,Telur Ayam Fresh"
     * }
     * </pre>
     *
     * @since 1.0
     */
    public static class IngredientRequest {

        /**
         * The ingredient string containing semicolon-separated pairs
         * of ingredient names and Tokopedia product names.
         */
        private String ingredientString;

        /**
         * Gets the ingredient string to be parsed.
         *
         * @return the ingredient string
         */
        public String getIngredientString() {
            return ingredientString;
        }

        /**
         * Sets the ingredient string to be parsed.
         *
         * @param ingredientString the ingredient string in the format
         *                        "ingredient1,tokopedia1;ingredient2,tokopedia2"
         */
        public void setIngredientString(String ingredientString) {
            this.ingredientString = ingredientString;
        }
    }
}
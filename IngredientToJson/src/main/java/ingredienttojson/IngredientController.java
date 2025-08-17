package ingredienttojson;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

// REST Controller for parsing ingredient strings into structured JSON format
@RestController
@RequestMapping("/ingredientToJson")
@Tag(name = "IngredientToJson", description = "API for parsing ingredient strings into structured JSON format")
public class IngredientController {

    // Parses ingredient string into structured JSON format via POST request
    @PostMapping(value = "/parse-ingredients", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Parse ingredients via POST",
            description = "Parses semicolon-separated ingredient pairs into structured JSON format"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Successfully parsed ingredients",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IngredientResponse.class),
                            examples = @ExampleObject(
                                    value = "[{\"ingredientName\":\"beras\",\"tokopediaName\":\"Beras Premium\"},{\"ingredientName\":\"telur\",\"tokopediaName\":\"Telur Ayam Fresh\"}]"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid ingredient string format",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = "[{\"error\":\"Invalid format: Each ingredient pair must have exactly 2 parts separated by comma\"}]"
                            )
                    )
            )
    })
    public ResponseEntity<List<Map<String, String>>> parseIngredients(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Request containing ingredient string to parse",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = IngredientRequest.class),
                            examples = @ExampleObject(
                                    value = "{\"ingredientString\":\"beras,Beras Premium;telur,Telur Ayam Fresh\"}"
                            )
                    )
            )
            @RequestBody IngredientRequest request) {
        try {
            List<Map<String, String>> ingredients = parseIngredientString(request.getIngredientString());
            return ResponseEntity.ok(ingredients);
        } catch (Exception e) {
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Invalid format: " + e.getMessage());
            return ResponseEntity.badRequest().body(Arrays.asList(errorMap));
        }
    }

    // Core parsing logic for ingredient strings
    private List<Map<String, String>> parseIngredientString(String ingredientString) {
        List<Map<String, String>> result = new ArrayList<>();

        if (ingredientString == null || ingredientString.trim().isEmpty()) {
            return result;
        }

        String[] ingredientPairs = ingredientString.split(";");

        for (String pair : ingredientPairs) {
            pair = pair.trim();
            if (pair.isEmpty()) {
                continue;
            }

            String[] parts = pair.split(",", 2);

            if (parts.length != 2) {
                throw new IllegalArgumentException("Each ingredient pair must have exactly 2 parts separated by comma. Found: " + pair);
            }

            String ingredientName = parts[0].trim();
            String tokopediaName = parts[1].trim();

            if (ingredientName.isEmpty() || tokopediaName.isEmpty()) {
                throw new IllegalArgumentException("Ingredient name and tokopedia name cannot be empty. Found: " + pair);
            }

            Map<String, String> ingredient = new LinkedHashMap<>();
            ingredient.put("ingredientName", ingredientName);
            ingredient.put("tokopediaName", tokopediaName);

            result.add(ingredient);
        }

        return result;
    }

    // Alternative GET endpoint for parsing ingredient strings using query parameters
    @GetMapping(value = "/parse-ingredients", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Parse ingredients via GET",
            description = "Parses semicolon-separated ingredient pairs using query parameter"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Successfully parsed ingredients",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IngredientResponse.class),
                            examples = @ExampleObject(
                                    value = "[{\"ingredientName\":\"beras\",\"tokopediaName\":\"Beras Premium\"}]"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid ingredient string format",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = "[{\"error\":\"Invalid format: Each ingredient pair must have exactly 2 parts separated by comma\"}]"
                            )
                    )
            )
    })
    public ResponseEntity<List<Map<String, String>>> parseIngredientsGet(
            @Parameter(
                    description = "Semicolon-separated ingredient pairs in format: ingredient1,tokopedia1;ingredient2,tokopedia2",
                    required = true,
                    example = "beras,Beras Premium;telur,Telur Ayam Fresh"
            )
            @RequestParam String ingredientString) {
        try {
            List<Map<String, String>> ingredients = parseIngredientString(ingredientString);
            return ResponseEntity.ok(ingredients);
        } catch (Exception e) {
            Map<String, String> errorMap = new HashMap<>();
            errorMap.put("error", "Invalid format: " + e.getMessage());
            return ResponseEntity.badRequest().body(Arrays.asList(errorMap));
        }
    }

    // Data Transfer Object for ingredient parsing POST requests
    @Schema(description = "Request object for ingredient parsing")
    public static class IngredientRequest {

        @Schema(
                description = "Semicolon-separated ingredient pairs",
                example = "beras,Beras Premium;telur,Telur Ayam Fresh",
                required = true
        )
        private String ingredientString;

        public String getIngredientString() {
            return ingredientString;
        }

        public void setIngredientString(String ingredientString) {
            this.ingredientString = ingredientString;
        }
    }

    // Response model for OpenAPI documentation
    @Schema(description = "Parsed ingredient object")
    public static class IngredientResponse {

        @Schema(description = "Original ingredient name", example = "beras")
        private String ingredientName;

        @Schema(description = "Corresponding Tokopedia product name", example = "Beras Premium")
        private String tokopediaName;

        public String getIngredientName() {
            return ingredientName;
        }

        public void setIngredientName(String ingredientName) {
            this.ingredientName = ingredientName;
        }

        public String getTokopediaName() {
            return tokopediaName;
        }

        public void setTokopediaName(String tokopediaName) {
            this.tokopediaName = tokopediaName;
        }
    }
}
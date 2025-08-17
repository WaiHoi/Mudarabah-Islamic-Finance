package ingredientspermeal;

import ingredientspermeal.dto.IngredientResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for ingredients extraction functionality
 */
@RestController
@RequestMapping("/ingredients")
@CrossOrigin(origins = "*")
@Tag(name = "IngredientsPerMeal", description = "API for extracting ingredients and quantities from dish names")
public class IngredientsController {

    private static final Logger logger = LoggerFactory.getLogger(IngredientsController.class);

    private final GeminiService geminiService;

    public IngredientsController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    /**
     * Get ingredients and quantities for a given dish
     */
    @PostMapping("/dish")
    @Operation(
            summary = "Get ingredients for a dish",
            description = "Retrieves ingredients and their quantities in grams for a given dish name using AI"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Successfully retrieved ingredients",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IngredientResponse.class),
                            examples = @ExampleObject(
                                    value = "[{\"ingredientName\":\"beras\",\"ingredientGrams\":100},{\"ingredientName\":\"telur\",\"ingredientGrams\":50}]"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid dish name provided",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IngredientResponse.class),
                            examples = @ExampleObject(
                                    value = "[]"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal server error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IngredientResponse.class),
                            examples = @ExampleObject(
                                    value = "[]"
                            )
                    )
            )
    })
    public Mono<ResponseEntity<List<IngredientResponse>>> getDishIngredients(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dish name to get ingredients for",
                    content = @Content(
                            examples = @ExampleObject(value = "{\"dishName\": \"nasi goreng\"}")
                    )
            )
            @RequestBody Map<String, String> request) {

        String dishName = request.get("dishName");

        if (dishName == null || dishName.trim().isEmpty()) {
            logger.warn("Empty dish name provided");
            return Mono.just(ResponseEntity.badRequest().build());
        }

        logger.info("Getting ingredients for dish: {}", dishName);

        return geminiService.getIngredientsWithQuantities(dishName)
                .map(ingredients -> {
                    logger.info("Found {} ingredients for {}", ingredients.size(), dishName);
                    return ResponseEntity.ok(ingredients);
                })
                .onErrorResume(error -> {
                    logger.error("Error processing dish {}: {}", dishName, error.getMessage());
                    return Mono.just(ResponseEntity.internalServerError().build());
                });
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    @Operation(
            summary = "Health check",
            description = "Returns service status and version information"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Service is healthy",
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(
                            value = "{\"status\":\"UP\",\"service\":\"Ingredients Per Meal API\",\"version\":\"1.0.0\"}"
                    )
            )
    )
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Ingredients Per Meal API",
                "version", "1.0.0"
        ));
    }
}
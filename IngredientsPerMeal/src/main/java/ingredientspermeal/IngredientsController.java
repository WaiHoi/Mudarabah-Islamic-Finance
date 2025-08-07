/**
 * IngredientsController.java
 */
package ingredientspermeal;

import ingredientspermeal.dto.IngredientResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for ingredients extraction functionality.
 *
 * <p>This controller provides HTTP endpoints for retrieving ingredient lists
 * and quantities for cooking dishes. It uses reactive programming with Spring
 * WebFlux to handle requests asynchronously.</p>
 *
 * <p>The controller accepts CORS requests from any origin to support
 * cross-origin web applications.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@RestController
@RequestMapping("/ingredients")
@CrossOrigin(origins = "*")
public class IngredientsController {

    private static final Logger logger = LoggerFactory.getLogger(IngredientsController.class);

    /**
     * Service for interacting with Gemini AI API.
     */
    private final GeminiService geminiService;

    /**
     * Constructs a new IngredientsController with the required GeminiService dependency.
     *
     * @param geminiService the service for AI-based ingredient extraction
     */
    public IngredientsController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    /**
     * Retrieves ingredients and their quantities for a given dish.
     *
     * <p>This endpoint accepts a POST request with a JSON body containing
     * the dish name and returns a list of ingredients with their quantities
     * in grams for one serving.</p>
     *
     * <p>Example request body:</p>
     * <pre>
     * {
     *   "dishName": "nasi goreng"
     * }
     * </pre>
     *
     * <p>Example response:</p>
     * <pre>
     * [
     *   {
     *     "ingredientName": "beras",
     *     "ingredientGrams": 100
     *   },
     *   {
     *     "ingredientName": "telur",
     *     "ingredientGrams": 50
     *   }
     * ]
     * </pre>
     *
     * @param request Map containing the dish name under "dishName" key
     * @return Mono containing ResponseEntity with list of ingredients and quantities,
     *         or bad request if dish name is missing/empty,
     *         or internal server error if processing fails
     */
    @PostMapping("/dish")
    public Mono<ResponseEntity<List<IngredientResponse>>> getDishIngredients(@RequestBody Map<String, String> request) {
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
     * Health check endpoint to verify service availability.
     *
     * <p>This endpoint provides a simple health check that returns service
     * status information. Useful for monitoring and load balancing.</p>
     *
     * <p>Example response:</p>
     * <pre>
     * {
     *   "status": "UP",
     *   "service": "Ingredients Per Meal API",
     *   "version": "1.0.0"
     * }
     * </pre>
     *
     * @return ResponseEntity containing service status information
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Ingredients Per Meal API",
                "version", "1.0.0"
        ));
    }
}
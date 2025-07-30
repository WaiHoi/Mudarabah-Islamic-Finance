package net.lab.controller;

import net.lab.dto.IngredientResponse;
import net.lab.service.GeminiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for ingredients extraction functionality.
 * Provides endpoints to get ingredients and their quantities for cooking dishes.
 */
@RestController
@RequestMapping("/ingredients")
@CrossOrigin(origins = "*")
public class IngredientsController {

    private static final Logger logger = LoggerFactory.getLogger(IngredientsController.class);

    private final GeminiService geminiService;

    public IngredientsController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    /**
     * Get ingredients and their quantities for a given dish.
     *
     * @param request Map containing the dish name
     * @return List of ingredients with their quantities in grams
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
     * Health check endpoint.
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
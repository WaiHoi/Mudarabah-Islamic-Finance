/**
 * IngredientResponse.java
 */
package ingredientspermeal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Data Transfer Object for ingredient information containing name and quantity in grams.
 *
 * <p>This class represents a single ingredient with its name and quantity
 * information. It is used as the response format for ingredient queries
 * and includes Jackson annotations for proper JSON serialization.</p>
 *
 * <p>The quantity is always expressed in grams for consistency across
 * different ingredient types and cooking measurements.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
public class IngredientResponse {

    /**
     * The name of the ingredient in Indonesian language.
     */
    @JsonProperty("ingredientName")
    private String ingredientName;

    /**
     * The quantity of the ingredient in grams for one serving.
     */
    @JsonProperty("ingredientGrams")
    private Integer ingredientGrams;

    /**
     * Default constructor for JSON deserialization.
     */
    public IngredientResponse() {}

    /**
     * Constructs an IngredientResponse with the specified name and quantity.
     *
     * @param ingredientName the name of the ingredient (must not be null)
     * @param ingredientGrams the quantity in grams (must be positive)
     */
    public IngredientResponse(String ingredientName, Integer ingredientGrams) {
        this.ingredientName = ingredientName;
        this.ingredientGrams = ingredientGrams;
    }

    /**
     * Gets the ingredient name.
     *
     * @return the ingredient name
     */
    public String getIngredientName() {
        return ingredientName;
    }

    /**
     * Sets the ingredient name.
     *
     * @param ingredientName the ingredient name to set
     */
    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    /**
     * Gets the ingredient quantity in grams.
     *
     * @return the quantity in grams
     */
    public Integer getIngredientGrams() {
        return ingredientGrams;
    }

    /**
     * Sets the ingredient quantity in grams.
     *
     * @param ingredientGrams the quantity in grams to set
     */
    public void setIngredientGrams(Integer ingredientGrams) {
        this.ingredientGrams = ingredientGrams;
    }

    /**
     * Returns a string representation of this ingredient.
     *
     * @return a formatted string containing ingredient name and quantity
     */
    @Override
    public String toString() {
        return String.format("IngredientResponse{ingredientName='%s', ingredientGrams=%d}",
                ingredientName, ingredientGrams);
    }
}
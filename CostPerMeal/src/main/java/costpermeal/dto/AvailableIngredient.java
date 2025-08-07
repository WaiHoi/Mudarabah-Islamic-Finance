package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Data Transfer Object representing an ingredient with available products for purchase.
 *
 * This class encapsulates the results of searching for a specific ingredient
 * across various shopping platforms. It contains metadata about the search
 * operation and a collection of available products that match the ingredient.
 *
 * Key Information:
 * - Search metadata (success status, product count)
 * - Ingredient identification (original name and search term used)
 * - Collection of available products with pricing and details
 * - Platform-specific information (e.g., Tokopedia search terms)
 *
 * Used by the cost calculation system to:
 * 1. Determine ingredient availability
 * 2. Find the best-priced product options
 * 3. Calculate cost per gram for recipe pricing
 *
 * The searchSuccess flag indicates whether the ingredient search yielded
 * usable results, helping the system identify missing ingredients that
 * cannot be priced.
 *
 * @JsonIgnoreProperties annotation ensures robust parsing of external
 * data sources with varying JSON structures.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AvailableIngredient {
    private String tokopediaName;
    private String ingredientName;
    private boolean searchSuccess;
    private int productCount;
    private List<Product> products;

    public String getTokopediaName() {
        return tokopediaName;
    }

    public void setTokopediaName(String tokopediaName) {
        this.tokopediaName = tokopediaName;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public boolean isSearchSuccess() {
        return searchSuccess;
    }

    public void setSearchSuccess(boolean searchSuccess) {
        this.searchSuccess = searchSuccess;
    }

    public int getProductCount() {
        return productCount;
    }

    public void setProductCount(int productCount) {
        this.productCount = productCount;
    }

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }
}
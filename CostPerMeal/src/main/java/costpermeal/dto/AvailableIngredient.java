// AvailableIngredient.java
package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Represents an ingredient with available products and search metadata.
 */
@Schema(description = "Available ingredient with search results and product listings")
@JsonIgnoreProperties(ignoreUnknown = true)
public class AvailableIngredient {

    @Schema(description = "Search term used on Tokopedia platform")
    private String tokopediaName;

    @Schema(description = "Original ingredient name", example = "tomato")
    private String ingredientName;

    @Schema(description = "Whether the ingredient search was successful", example = "true")
    private boolean searchSuccess;

    @Schema(description = "Number of products found", example = "5")
    private int productCount;

    @Schema(description = "List of available products for this ingredient")
    private List<Product> products;

    // Getters and setters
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
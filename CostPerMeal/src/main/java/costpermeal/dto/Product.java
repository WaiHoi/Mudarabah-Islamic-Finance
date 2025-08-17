// Product.java
package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents a product available for purchase with pricing and weight information.
 */
@Schema(description = "Product information with pricing and weight details")
@JsonIgnoreProperties(ignoreUnknown = true)
public class Product {

    @Schema(description = "Name of the shop selling the product", example = "Fresh Market")
    private String shopName;

    @Schema(description = "Product price", example = "5000.0")
    private double priceNumber;

    @Schema(description = "Weight and pricing information")
    private Weight weight;

    @Schema(description = "Direct URL to the product page")
    private String productUrl;

    @Schema(description = "Shop's main URL")
    private String shopUrl;

    @Schema(description = "Name of the product", example = "Fresh Tomatoes 500g")
    private String productName;

    // Getters and setters
    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public double getPriceNumber() {
        return priceNumber;
    }

    public void setPriceNumber(double priceNumber) {
        this.priceNumber = priceNumber;
    }

    public Weight getWeight() {
        return weight;
    }

    public void setWeight(Weight weight) {
        this.weight = weight;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }

    public String getShopUrl() {
        return shopUrl;
    }

    public void setShopUrl(String shopUrl) {
        this.shopUrl = shopUrl;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }
}
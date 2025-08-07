package costpermeal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Data Transfer Object representing a product available for purchase.
 *
 * This class models individual products found during ingredient searches,
 * containing pricing, weight, and source information from various shops.
 * Each product represents a potential source for purchasing an ingredient
 * needed in a recipe.
 *
 * Key Information:
 * - Shop details (name and URL)
 * - Product pricing and identification
 * - Weight/quantity information with calculated price per gram
 * - Product URL for direct purchasing
 *
 * Used by the cost calculation system to determine the most cost-effective
 * source for each ingredient in a recipe. The system typically selects
 * the product with the lowest price per gram for cost calculations.
 *
 * @JsonIgnoreProperties annotation ensures flexibility when parsing
 * external data sources with varying JSON structures.
 *
 * @author Cost Per Meal Application
 * @version 1.0
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Product {
    private String shopName;
    private double priceNumber;
    private Weight weight;
    private String productUrl;
    private String shopUrl;
    private String productName;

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
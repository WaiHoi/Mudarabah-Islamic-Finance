package net.lab.products.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Product information from e-commerce API with enriched quantity data.
 */
public class Product {
    private String name;
    private Price price;
    private Shop shop;

    // Enriched fields (calculated)
    private ProductQuantity quantity;
    private Double pricePerGram;

    // API response fields
    @JsonProperty("reviewCount")
    private String description;

    private Double rating;

    @JsonProperty("sold")
    private String soldText;

    @JsonProperty("imageUrl")
    private String imageUrl;

    @JsonProperty("id")
    private String productId;

    @JsonProperty("url")
    private String productUrl;

    // Standard getters and setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Price getPrice() { return price; }
    public void setPrice(Price price) { this.price = price; }

    public Shop getShop() { return shop; }
    public void setShop(Shop shop) { this.shop = shop; }

    public ProductQuantity getQuantity() { return quantity; }
    public void setQuantity(ProductQuantity quantity) { this.quantity = quantity; }

    public Double getPricePerGram() { return pricePerGram; }
    public void setPricePerGram(Double pricePerGram) { this.pricePerGram = pricePerGram; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    /**
     * Parse sold count from text representation.
     */
    public Integer getSoldCount() {
        if (soldText != null && !soldText.trim().isEmpty()) {
            try {
                String cleanSold = soldText.replaceAll("[^\\d]", "");
                return !cleanSold.isEmpty() ? Integer.parseInt(cleanSold) : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    public void setSoldCount(Integer soldCount) {
        this.soldText = soldCount != null ? soldCount.toString() : null;
    }

    // Additional getters/setters for API fields
    public String getSoldText() { return soldText; }
    public void setSoldText(String soldText) { this.soldText = soldText; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getProductUrl() { return productUrl; }
    public void setProductUrl(String productUrl) { this.productUrl = productUrl; }
}
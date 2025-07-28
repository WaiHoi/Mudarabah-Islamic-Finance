package net.lab.dto;

/**
 * Represents a product from the input file
 */
public class Product {
    private String productName;
    private String tokopediaName;

    public Product() {}

    public Product(String productName, String tokopediaName) {
        this.productName = productName;
        this.tokopediaName = tokopediaName;
    }

    // Getters and setters
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getTokopediaName() { return tokopediaName; }
    public void setTokopediaName(String tokopediaName) { this.tokopediaName = tokopediaName; }

    @Override
    public String toString() {
        return String.format("Product{productName='%s', tokopediaName='%s'}", productName, tokopediaName);
    }
}
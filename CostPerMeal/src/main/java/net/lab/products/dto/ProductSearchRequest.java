package net.lab.products.dto;

public class ProductSearchRequest {
    private String productName;

    public ProductSearchRequest() {}

    public ProductSearchRequest(String productName) {
        this.productName = productName;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }
}
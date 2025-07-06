package net.lab.products.dto;

import java.util.List;

// Main wrapper for the API response
public class ProductApiResponse {
    private List<Product> products;

    public ProductApiResponse() {}

    // Add constructor that takes List<Product>
    public ProductApiResponse(List<Product> products) {
        this.products = products;
    }

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }
}
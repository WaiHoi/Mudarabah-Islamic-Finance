package net.lab.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Tokopedia API Response DTO
 */
public class TokopediaResponse {
    private String searchTerm;
    private boolean success;
    private int totalProducts;
    private long timestamp;
    private List<TokopediaProduct> products;

    // Getters and setters
    public String getSearchTerm() { return searchTerm; }
    public void setSearchTerm(String searchTerm) { this.searchTerm = searchTerm; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public List<TokopediaProduct> getProducts() { return products; }
    public void setProducts(List<TokopediaProduct> products) { this.products = products; }
}

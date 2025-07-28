package net.lab.dto;

public class ProductResult {
    private String productName;
    private String tokopediaName;
    private long price;
    private String priceText;
    private String url;
    private boolean found;

    public ProductResult() {}

    public ProductResult(String productName, String tokopediaName) {
        this.productName = productName;
        this.tokopediaName = tokopediaName;
        this.found = false;
    }

    // Getters and setters
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getTokopediaName() { return tokopediaName; }
    public void setTokopediaName(String tokopediaName) { this.tokopediaName = tokopediaName; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }

    public String getPriceText() { return priceText; }
    public void setPriceText(String priceText) { this.priceText = priceText; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public boolean isFound() { return found; }
    public void setFound(boolean found) { this.found = found; }

    @Override
    public String toString() {
        return String.format("%s,%s,%s,%d,%s",
                productName, tokopediaName, priceText, price, url);
    }
}
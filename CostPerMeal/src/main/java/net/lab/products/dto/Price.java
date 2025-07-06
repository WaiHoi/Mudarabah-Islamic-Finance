package net.lab.products.dto;

import com.fasterxml.jackson.annotation.JsonCreator;

public class Price {
    private String text;
    private double number;

    // Default constructor
    public Price() {}

    // Constructor for object format
    public Price(String text, double number) {
        this.text = text;
        this.number = number;
    }

    // CRITICAL: This handles string prices from API
    @JsonCreator
    public static Price fromString(String priceString) {
        if (priceString == null || priceString.trim().isEmpty()) {
            return new Price("Rp0", 0.0);
        }

        double number = parseNumberFromPriceString(priceString);
        return new Price(priceString, number);
    }

    // CRITICAL: Parse Indonesian price format
    private static double parseNumberFromPriceString(String priceString) {
        try {
            String cleanPrice = priceString.toLowerCase()
                    .replace("rp", "")
                    .replace(" ", "")
                    .trim();

            // Handle Indonesian thousand separators
            if (cleanPrice.contains(".")) {
                String[] parts = cleanPrice.split("\\.");
                if (parts.length == 2 && parts[1].length() == 3) {
                    // "18.000" = 18000 (thousand separator)
                    cleanPrice = parts[0] + parts[1];
                }
            }

            return Double.parseDouble(cleanPrice);

        } catch (NumberFormatException e) {
            System.err.println("⚠️ Failed to parse price: " + priceString);
            return 0.0;
        }
    }

    // Getters and setters
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public double getNumber() { return number; }
    public void setNumber(double number) { this.number = number; }

    public boolean isValid() { return number > 0; }

    @Override
    public String toString() {
        return String.format("Price{text='%s', number=%.2f}", text, number);
    }
}
package restaurantanalyzer;

import io.swagger.v3.oas.annotations.media.Schema;

// Data Transfer Object (DTO) for restaurant analysis requests
@Schema(description = "Request object for restaurant analysis containing Google Maps URL")
public class RestaurantAnalysisRequest {

    // Google Maps URL of the restaurant to analyze
    @Schema(description = "Google Maps URL of the restaurant to analyze",
            example = "https://maps.google.com/maps?cid=1234567890",
            required = true)
    private String googleMapsLink;

    // Default constructor
    public RestaurantAnalysisRequest() {}

    // Constructor with Google Maps URL
    public RestaurantAnalysisRequest(String googleMapsLink) {
        this.googleMapsLink = googleMapsLink;
    }

    // Gets the Google Maps URL
    public String getGoogleMapsLink() {
        return googleMapsLink;
    }

    // Sets the Google Maps URL
    public void setGoogleMapsLink(String googleMapsLink) {
        this.googleMapsLink = googleMapsLink;
    }

    // Returns a string representation of the request
    @Override
    public String toString() {
        return "RestaurantAnalysisRequest{" +
                "googleMapsLink='" + googleMapsLink + '\'' +
                '}';
    }
}
package restaurantanalyzer;

/**
 * DTO for restaurant analysis request
 */
public class RestaurantAnalysisRequest {
    private String googleMapsLink;

    // Constructors
    public RestaurantAnalysisRequest() {}

    public RestaurantAnalysisRequest(String googleMapsLink) {  // <- SIMPLIFIED CONSTRUCTOR
        this.googleMapsLink = googleMapsLink;
    }

    // Getters and Setters
    public String getGoogleMapsLink() {
        return googleMapsLink;
    }

    public void setGoogleMapsLink(String googleMapsLink) {
        this.googleMapsLink = googleMapsLink;
    }

    @Override
    public String toString() {
        return "RestaurantAnalysisRequest{" +
                "googleMapsLink='" + googleMapsLink + '\'' +  // <- SIMPLIFIED toString()
                '}';
    }
}
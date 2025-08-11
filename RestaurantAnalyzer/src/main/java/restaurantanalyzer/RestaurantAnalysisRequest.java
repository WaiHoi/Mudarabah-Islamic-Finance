package restaurantanalyzer;

/**
 * Data Transfer Object (DTO) for restaurant analysis requests.
 * Contains the Google Maps URL to be analyzed.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class RestaurantAnalysisRequest {

    /**
     * Google Maps URL of the restaurant to analyze.
     */
    private String googleMapsLink;

    /**
     * Default constructor for RestaurantAnalysisRequest.
     */
    public RestaurantAnalysisRequest() {}

    /**
     * Constructor with Google Maps URL.
     *
     * @param googleMapsLink The Google Maps URL to analyze
     */
    public RestaurantAnalysisRequest(String googleMapsLink) {
        this.googleMapsLink = googleMapsLink;
    }

    /**
     * Gets the Google Maps URL.
     *
     * @return The Google Maps URL
     */
    public String getGoogleMapsLink() {
        return googleMapsLink;
    }

    /**
     * Sets the Google Maps URL.
     *
     * @param googleMapsLink The Google Maps URL to set
     */
    public void setGoogleMapsLink(String googleMapsLink) {
        this.googleMapsLink = googleMapsLink;
    }

    /**
     * Returns a string representation of the request.
     *
     * @return String containing the Google Maps URL
     */
    @Override
    public String toString() {
        return "RestaurantAnalysisRequest{" +
                "googleMapsLink='" + googleMapsLink + '\'' +
                '}';
    }
}
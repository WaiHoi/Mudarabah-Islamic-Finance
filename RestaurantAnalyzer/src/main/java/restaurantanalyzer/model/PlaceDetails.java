package restaurantanalyzer.model;

import java.util.List;

/**
 * Represents detailed information about a restaurant place retrieved from Google Places API.
 * This class contains comprehensive data including location, ratings, reviews, and operational details.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class PlaceDetails {

    /**
     * Unique identifier for the place from Google Places API.
     */
    private String placeId;

    /**
     * Name of the restaurant or establishment.
     */
    private String name;

    /**
     * Complete formatted address of the restaurant.
     */
    private String formattedAddress;

    /**
     * Average rating of the restaurant (typically 1.0 to 5.0).
     */
    private double rating;

    /**
     * Total number of user ratings submitted for this place.
     */
    private int userRatingsTotal;

    /**
     * List of opening hours for each day of the week.
     */
    private List<String> openingHours;

    /**
     * Price level of the restaurant (0=Free, 1=Inexpensive, 2=Moderate, 3=Expensive, 4=Very Expensive).
     */
    private int priceLevel;

    /**
     * Official website URL of the restaurant.
     */
    private String website;

    /**
     * Phone number of the restaurant in formatted form.
     */
    private String phoneNumber;

    /**
     * Editorial summary or description of the restaurant from Google Places.
     */
    private String editorialSummary;

    /**
     * List of customer reviews for this restaurant.
     */
    private List<Review> reviews;

    /**
     * Default constructor for PlaceDetails.
     */
    public PlaceDetails() {}

    /**
     * Constructor with basic place information.
     *
     * @param placeId Unique identifier for the place
     * @param name Name of the restaurant
     */
    public PlaceDetails(String placeId, String name) {
        this.placeId = placeId;
        this.name = name;
    }

    /**
     * Gets the unique place identifier.
     *
     * @return The place ID from Google Places API
     */
    public String getPlaceId() { return placeId; }

    /**
     * Sets the unique place identifier.
     *
     * @param placeId The place ID to set
     */
    public void setPlaceId(String placeId) { this.placeId = placeId; }

    /**
     * Gets the restaurant name.
     *
     * @return The name of the restaurant
     */
    public String getName() { return name; }

    /**
     * Sets the restaurant name.
     *
     * @param name The name to set
     */
    public void setName(String name) { this.name = name; }

    /**
     * Gets the formatted address.
     *
     * @return The complete formatted address
     */
    public String getFormattedAddress() { return formattedAddress; }

    /**
     * Sets the formatted address.
     *
     * @param formattedAddress The formatted address to set
     */
    public void setFormattedAddress(String formattedAddress) { this.formattedAddress = formattedAddress; }

    /**
     * Gets the average rating.
     *
     * @return The rating value (typically 1.0 to 5.0)
     */
    public double getRating() { return rating; }

    /**
     * Sets the average rating.
     *
     * @param rating The rating to set
     */
    public void setRating(double rating) { this.rating = rating; }

    /**
     * Gets the total number of user ratings.
     *
     * @return The total count of ratings
     */
    public int getUserRatingsTotal() { return userRatingsTotal; }

    /**
     * Sets the total number of user ratings.
     *
     * @param userRatingsTotal The total count to set
     */
    public void setUserRatingsTotal(int userRatingsTotal) { this.userRatingsTotal = userRatingsTotal; }

    /**
     * Gets the opening hours.
     *
     * @return List of opening hours for each day
     */
    public List<String> getOpeningHours() { return openingHours; }

    /**
     * Sets the opening hours.
     *
     * @param openingHours List of opening hours to set
     */
    public void setOpeningHours(List<String> openingHours) { this.openingHours = openingHours; }

    /**
     * Gets the price level.
     *
     * @return Price level (0-4 scale)
     */
    public int getPriceLevel() { return priceLevel; }

    /**
     * Sets the price level.
     *
     * @param priceLevel The price level to set (0-4)
     */
    public void setPriceLevel(int priceLevel) { this.priceLevel = priceLevel; }

    /**
     * Gets the website URL.
     *
     * @return The official website URL
     */
    public String getWebsite() { return website; }

    /**
     * Sets the website URL.
     *
     * @param website The website URL to set
     */
    public void setWebsite(String website) { this.website = website; }

    /**
     * Gets the phone number.
     *
     * @return The formatted phone number
     */
    public String getPhoneNumber() { return phoneNumber; }

    /**
     * Sets the phone number.
     *
     * @param phoneNumber The phone number to set
     */
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    /**
     * Gets the editorial summary.
     *
     * @return The editorial summary or description
     */
    public String getEditorialSummary() { return editorialSummary; }

    /**
     * Sets the editorial summary.
     *
     * @param editorialSummary The editorial summary to set
     */
    public void setEditorialSummary(String editorialSummary) { this.editorialSummary = editorialSummary; }

    /**
     * Gets the list of reviews.
     *
     * @return List of customer reviews
     */
    public List<Review> getReviews() { return reviews; }

    /**
     * Sets the list of reviews.
     *
     * @param reviews List of reviews to set
     */
    public void setReviews(List<Review> reviews) { this.reviews = reviews; }
}
package restaurantanalyzer.model;

import java.util.List;

// Represents detailed information about a restaurant place retrieved from Google Places API
public class PlaceDetails {

    // Unique identifier for the place from Google Places API
    private String placeId;

    // Name of the restaurant or establishment
    private String name;

    // Complete formatted address of the restaurant
    private String formattedAddress;

    // Average rating of the restaurant (typically 1.0 to 5.0)
    private double rating;

    // Total number of user ratings submitted for this place
    private int userRatingsTotal;

    // List of opening hours for each day of the week
    private List<String> openingHours;

    // Price level of the restaurant (0=Free, 1=Inexpensive, 2=Moderate, 3=Expensive, 4=Very Expensive)
    private int priceLevel;

    // Official website URL of the restaurant
    private String website;

    // Phone number of the restaurant in formatted form
    private String phoneNumber;

    // Editorial summary or description of the restaurant from Google Places
    private String editorialSummary;

    // List of customer reviews for this restaurant
    private List<Review> reviews;

    // Default constructor
    public PlaceDetails() {}

    // Constructor with basic place information
    public PlaceDetails(String placeId, String name) {
        this.placeId = placeId;
        this.name = name;
    }

    // Gets the unique place identifier
    public String getPlaceId() { return placeId; }

    // Sets the unique place identifier
    public void setPlaceId(String placeId) { this.placeId = placeId; }

    // Gets the restaurant name
    public String getName() { return name; }

    // Sets the restaurant name
    public void setName(String name) { this.name = name; }

    // Gets the formatted address
    public String getFormattedAddress() { return formattedAddress; }

    // Sets the formatted address
    public void setFormattedAddress(String formattedAddress) { this.formattedAddress = formattedAddress; }

    // Gets the average rating
    public double getRating() { return rating; }

    // Sets the average rating
    public void setRating(double rating) { this.rating = rating; }

    // Gets the total number of user ratings
    public int getUserRatingsTotal() { return userRatingsTotal; }

    // Sets the total number of user ratings
    public void setUserRatingsTotal(int userRatingsTotal) { this.userRatingsTotal = userRatingsTotal; }

    // Gets the opening hours
    public List<String> getOpeningHours() { return openingHours; }

    // Sets the opening hours
    public void setOpeningHours(List<String> openingHours) { this.openingHours = openingHours; }

    // Gets the price level
    public int getPriceLevel() { return priceLevel; }

    // Sets the price level
    public void setPriceLevel(int priceLevel) { this.priceLevel = priceLevel; }

    // Gets the website URL
    public String getWebsite() { return website; }

    // Sets the website URL
    public void setWebsite(String website) { this.website = website; }

    // Gets the phone number
    public String getPhoneNumber() { return phoneNumber; }

    // Sets the phone number
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    // Gets the editorial summary
    public String getEditorialSummary() { return editorialSummary; }

    // Sets the editorial summary
    public void setEditorialSummary(String editorialSummary) { this.editorialSummary = editorialSummary; }

    // Gets the list of reviews
    public List<Review> getReviews() { return reviews; }

    // Sets the list of reviews
    public void setReviews(List<Review> reviews) { this.reviews = reviews; }
}
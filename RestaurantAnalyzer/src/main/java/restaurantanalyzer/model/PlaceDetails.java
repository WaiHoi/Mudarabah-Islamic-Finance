package restaurantanalyzer.model;

import java.util.List;

public class PlaceDetails {
    private String placeId;
    private String name;
    private String formattedAddress;
    private double rating;
    private int userRatingsTotal;
    private List<String> openingHours;
    private int priceLevel;
    private String website;
    private String phoneNumber;
    private String editorialSummary;
    private List<Review> reviews; // Added missing field

    public PlaceDetails() {}

    public PlaceDetails(String placeId, String name) {
        this.placeId = placeId;
        this.name = name;
    }

    // Getters and Setters
    public String getPlaceId() { return placeId; }
    public void setPlaceId(String placeId) { this.placeId = placeId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFormattedAddress() { return formattedAddress; }
    public void setFormattedAddress(String formattedAddress) { this.formattedAddress = formattedAddress; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getUserRatingsTotal() { return userRatingsTotal; }
    public void setUserRatingsTotal(int userRatingsTotal) { this.userRatingsTotal = userRatingsTotal; }

    public List<String> getOpeningHours() { return openingHours; }
    public void setOpeningHours(List<String> openingHours) { this.openingHours = openingHours; }

    public int getPriceLevel() { return priceLevel; }
    public void setPriceLevel(int priceLevel) { this.priceLevel = priceLevel; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getEditorialSummary() { return editorialSummary; }
    public void setEditorialSummary(String editorialSummary) { this.editorialSummary = editorialSummary; }

    public List<Review> getReviews() { return reviews; }
    public void setReviews(List<Review> reviews) { this.reviews = reviews; }
}
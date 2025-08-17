package restaurantanalyzer.service;

import restaurantanalyzer.ApiConfig;
import restaurantanalyzer.model.PlaceDetails;
import restaurantanalyzer.model.Review;
import restaurantanalyzer.util.HttpUtils;
import restaurantanalyzer.util.JsonUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Client service for interacting with Google Places API
@Service
public class GooglePlacesClient {

    // Configuration containing API keys and endpoints
    private final ApiConfig config;

    // Constructor that initializes the client with API configuration
    public GooglePlacesClient(ApiConfig config) {
        this.config = config;
    }

    // Fetches comprehensive place details using a place ID or coordinates
    public PlaceDetails getPlaceDetails(String placeId) {
        try {
            System.out.println("🔍 Fetching place details for Place ID: " + placeId);

            // Check if this is a coordinates-based identifier
            if (placeId.startsWith("COORDINATES:")) {
                String[] parts = placeId.substring("COORDINATES:".length()).split(",");
                if (parts.length == 2) {
                    try {
                        double lat = Double.parseDouble(parts[0]);
                        double lng = Double.parseDouble(parts[1]);
                        return getPlaceByCoordinates(lat, lng);
                    } catch (NumberFormatException e) {
                        System.err.println("❌ Invalid coordinates format: " + placeId);
                        return null;
                    }
                }
            }

            // Try the place ID directly first
            PlaceDetails result = tryDirectPlaceId(placeId);
            if (result != null) {
                return result;
            }

            // If place ID fails and it's /g/ format, we need coordinates
            // This should have been handled in the URL parser, but as fallback we can't do much
            System.err.println("❌ Place ID '" + placeId + "' is invalid and no coordinates available for fallback");
            return null;

        } catch (Exception e) {
            System.err.println("💥 Error fetching place details: " + e.getMessage());
            return null;
        }
    }

    // Finds a place using geographic coordinates
    private PlaceDetails getPlaceByCoordinates(double lat, double lng) {
        try {
            System.out.println("🔍 Searching by coordinates: " + lat + ", " + lng);

            String requestUrl = ApiConfig.PLACES_API_NEARBYSEARCH_URL +
                    "?location=" + lat + "," + lng +
                    "&radius=100" +
                    "&type=restaurant" +
                    "&key=" + config.getGoogleApiKey();

            String response = HttpUtils.makeHttpRequest(requestUrl);

            if (response != null && (response.contains("\"status\" : \"OK\"") || response.contains("\"status\":\"OK\""))) {
                System.out.println("✅ Coordinates search successful");

                Pattern placeIdPattern = Pattern.compile("\"place_id\"\\s*:\\s*\"([^\"]+)\"");
                Matcher placeIdMatcher = placeIdPattern.matcher(response);

                if (placeIdMatcher.find()) {
                    String nearbyPlaceId = placeIdMatcher.group(1);
                    System.out.println("🎯 Found nearby restaurant with place_id: " + nearbyPlaceId);

                    PlaceDetails details = getPlaceDetailsWithValidId(nearbyPlaceId);
                    if (details != null) {
                        System.out.println("✅ Successfully retrieved place details via coordinates: " + details.getName());
                        return details;
                    }
                } else {
                    System.out.println("❌ No place_id found in coordinates search response");
                }
            } else {
                System.err.println("❌ Coordinates search failed: " + (response != null ? response.substring(0, Math.min(200, response.length())) : "No response"));
            }

            return null;

        } catch (Exception e) {
            System.err.println("❌ Coordinates search error: " + e.getMessage());
            return null;
        }
    }

    // Fetches detailed place information using a validated place ID
    private PlaceDetails getPlaceDetailsWithValidId(String validPlaceId) {
        try {
            String requestUrl = ApiConfig.PLACES_API_DETAILS_URL + "?place_id=" + validPlaceId +
                    "&fields=name,formatted_address,rating,user_ratings_total,opening_hours,price_level,website,formatted_phone_number," +
                    "review,photo,editorial_summary" +
                    "&key=" + config.getGoogleApiKey();

            String response = HttpUtils.makeHttpRequest(requestUrl);

            if (response != null && (response.contains("\"status\" : \"OK\"") || response.contains("\"status\":\"OK\""))) {
                System.out.println("✅ Successfully retrieved full place details");
                return parsePlaceDetails(response, validPlaceId);
            } else {
                System.err.println("❌ Failed to get details for valid place ID: " + validPlaceId);
            }

        } catch (Exception e) {
            System.err.println("❌ Error getting details for valid place ID: " + e.getMessage());
        }

        return null;
    }

    // Attempts to fetch place details using a place ID directly
    private PlaceDetails tryDirectPlaceId(String placeId) {
        try {
            String requestUrl = ApiConfig.PLACES_API_DETAILS_URL + "?place_id=" + placeId +
                    "&fields=name,formatted_address,rating,user_ratings_total,opening_hours,price_level,website,formatted_phone_number," +
                    "review,photo,editorial_summary" +
                    "&key=" + config.getGoogleApiKey();

            String response = HttpUtils.makeHttpRequest(requestUrl);

            if (response == null) {
                System.err.println("❌ Failed to get response from Place Details API");
                return null;
            }

            if (response.contains("\"status\" : \"OK\"") || response.contains("\"status\":\"OK\"")) {
                System.out.println("✅ Successfully retrieved place details with direct place ID");
                return parsePlaceDetails(response, placeId);
            } else {
                System.err.println("❌ Direct place ID failed: " + response);
                return null;
            }
        } catch (Exception e) {
            System.err.println("❌ Error with direct place ID: " + e.getMessage());
            return null;
        }
    }

    // Finds a place ID using coordinates with the Nearby Search API
    public String findPlaceIdByCoordinates(double lat, double lng) {
        try {
            String requestUrl = ApiConfig.PLACES_API_NEARBYSEARCH_URL +
                    "?location=" + lat + "," + lng +
                    "&radius=100" +
                    "&type=restaurant" +
                    "&key=" + config.getGoogleApiKey();

            System.out.println("Searching for places near coordinates: " + lat + ", " + lng);
            String response = HttpUtils.makeHttpRequest(requestUrl);
            if (response == null) {
                System.err.println("Failed to get response from Nearby Search API");
                return null;
            }

            if (response.contains("\"results\" : []") || response.contains("\"results\":[]")) {
                System.out.println("No places found near these coordinates. Trying with larger radius...");
                requestUrl = ApiConfig.PLACES_API_NEARBYSEARCH_URL +
                        "?location=" + lat + "," + lng +
                        "&radius=500" +
                        "&key=" + config.getGoogleApiKey();

                response = HttpUtils.makeHttpRequest(requestUrl);
                if (response == null) {
                    System.err.println("Failed to get response from Nearby Search API (larger radius)");
                    return null;
                }
            }

            Pattern placeIdPattern = Pattern.compile("\"place_id\"\\s*:\\s*\"([^\"]+)\"");
            Matcher placeIdMatcher = placeIdPattern.matcher(response);

            if (placeIdMatcher.find()) {
                String placeId = placeIdMatcher.group(1);
                System.out.println("Found Place ID by coordinates: " + placeId);
                return placeId;
            } else {
                System.out.println("No places found near coordinates " + lat + ", " + lng);
                return null;
            }

        } catch (Exception e) {
            System.err.println("Error finding place by coordinates: " + e.getMessage());
            return null;
        }
    }

    // Parses a Google Places API JSON response into a PlaceDetails object
    private PlaceDetails parsePlaceDetails(String jsonResponse, String placeId) {
        PlaceDetails details = new PlaceDetails(placeId, JsonUtils.extractJsonString(jsonResponse, "name", "Unknown Shop"));

        details.setFormattedAddress(JsonUtils.extractJsonString(jsonResponse, "formatted_address", ""));
        details.setRating(JsonUtils.extractJsonDouble(jsonResponse, "rating", 0.0));
        details.setUserRatingsTotal(JsonUtils.extractJsonInt(jsonResponse, "user_ratings_total", 0));
        details.setPriceLevel(JsonUtils.extractJsonInt(jsonResponse, "price_level", -1));
        details.setWebsite(JsonUtils.extractJsonString(jsonResponse, "website", ""));
        details.setPhoneNumber(JsonUtils.extractJsonString(jsonResponse, "formatted_phone_number", ""));
        details.setEditorialSummary(JsonUtils.extractEditorialSummary(jsonResponse));
        details.setOpeningHours(JsonUtils.extractOpeningHours(jsonResponse));

        List<Review> reviews = parseReviews(jsonResponse);
        details.setReviews(reviews);
        System.out.println("Extracted " + reviews.size() + " reviews from API response");

        return details;
    }

    // Parses customer reviews from the Google Places API response
    private List<Review> parseReviews(String jsonResponse) {
        List<Review> reviews = new ArrayList<>();

        try {
            Pattern reviewsPattern = Pattern.compile("\"reviews\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
            Matcher reviewsMatcher = reviewsPattern.matcher(jsonResponse);

            if (reviewsMatcher.find()) {
                String reviewsText = reviewsMatcher.group(1);
                Pattern reviewPattern = Pattern.compile("\\{(.*?)\\}(?=\\s*,\\s*\\{|\\s*$)", Pattern.DOTALL);
                Matcher reviewMatcher = reviewPattern.matcher(reviewsText);

                while (reviewMatcher.find()) {
                    String reviewJson = "{" + reviewMatcher.group(1) + "}";
                    Review review = parseIndividualReview(reviewJson);
                    if (review != null) {
                        reviews.add(review);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error parsing reviews: " + e.getMessage());
        }

        return reviews;
    }

    // Parses a single review object from JSON data
    private Review parseIndividualReview(String reviewJson) {
        try {
            String text = JsonUtils.extractJsonString(reviewJson, "text", "");
            int rating = JsonUtils.extractJsonInt(reviewJson, "rating", 0);
            String author = JsonUtils.extractJsonString(reviewJson, "author_name", "Anonymous");
            String time = JsonUtils.extractJsonString(reviewJson, "relative_time_description", "");

            if (!text.isEmpty() && rating > 0) {
                return new Review(text, rating, author, time);
            }
        } catch (Exception e) {
            System.err.println("Error parsing individual review: " + e.getMessage());
        }
        return null;
    }
}
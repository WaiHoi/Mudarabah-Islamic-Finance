package restaurantanalyzer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiConfig {

    // API Keys - Set these via environment variables or application.properties
    // Example: google.api.key=YOUR_GOOGLE_API_KEY in application.properties
    @Value("${google.api.key:AIzaSyCbcgC-ic-5eKRoqc7lo2CUvn74R39us08}")
    private String googleApiKey;

    @Value("${gemini.api.key:AIzaSyATBkfDqPahQi7aSmjkngqA4GjtSR0bQJ8}")
    private String geminiApiKey;

    // For backward compatibility, keep these static references
    public static final String GOOGLE_API_KEY = System.getProperty("google.api.key", "AIzaSyCbcgC-ic-5eKRoqc7lo2CUvn74R39us08");
    public static final String GEMINI_API_KEY = System.getProperty("gemini.api.key", "AIzaSyATBkfDqPahQi7aSmjkngqA4GjtSR0bQJ8");

    // API endpoints
    public static final String PLACES_API_DETAILS_URL = "https://maps.googleapis.com/maps/api/place/details/json";
    public static final String PLACES_API_TEXTSEARCH_URL = "https://maps.googleapis.com/maps/api/place/textsearch/json";
    public static final String PLACES_API_NEARBYSEARCH_URL = "https://maps.googleapis.com/maps/api/place/nearbysearch/json";
    public static final String GEOCODE_API_URL = "https://maps.googleapis.com/maps/api/geocode/json";
    public static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-pro:generateContent?key=";

    public String getGoogleApiKey() {
        return googleApiKey;
    }

    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty() && !geminiApiKey.equals("YOUR_GEMINI_API_KEY_HERE");
    }

    public boolean hasValidGoogleApiKey() {
        return googleApiKey != null && !googleApiKey.trim().isEmpty() && !googleApiKey.equals("YOUR_GOOGLE_API_KEY_HERE");
    }
}
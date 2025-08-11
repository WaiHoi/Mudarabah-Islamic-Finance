package restaurantanalyzer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for API keys and endpoints used by the restaurant analyzer.
 * Manages Google Places API and Gemini AI API credentials and URLs.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@Configuration
public class ApiConfig {

    /**
     * Google API key injected from application properties or environment.
     */
    @Value("${google.api.key:AIzaSyCbcgC-ic-5eKRoqc7lo2CUvn74R39us08}")
    private String googleApiKey;

    /**
     * Gemini AI API key injected from application properties or environment.
     */
    @Value("${gemini.api.key:AIzaSyATBkfDqPahQi7aSmjkngqA4GjtSR0bQJ8}")
    private String geminiApiKey;

    /**
     * Static Google API key for backward compatibility.
     */
    public static final String GOOGLE_API_KEY = System.getProperty("google.api.key", "AIzaSyCbcgC-ic-5eKRoqc7lo2CUvn74R39us08");

    /**
     * Static Gemini API key for backward compatibility.
     */
    public static final String GEMINI_API_KEY = System.getProperty("gemini.api.key", "AIzaSyATBkfDqPahQi7aSmjkngqA4GjtSR0bQJ8");

    /**
     * Google Places API Details endpoint URL.
     */
    public static final String PLACES_API_DETAILS_URL = "https://maps.googleapis.com/maps/api/place/details/json";

    /**
     * Google Places API Text Search endpoint URL.
     */
    public static final String PLACES_API_TEXTSEARCH_URL = "https://maps.googleapis.com/maps/api/place/textsearch/json";

    /**
     * Google Places API Nearby Search endpoint URL.
     */
    public static final String PLACES_API_NEARBYSEARCH_URL = "https://maps.googleapis.com/maps/api/place/nearbysearch/json";

    /**
     * Google Geocoding API endpoint URL.
     */
    public static final String GEOCODE_API_URL = "https://maps.googleapis.com/maps/api/geocode/json";

    /**
     * Gemini AI API endpoint URL for content generation.
     */
    public static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-pro:generateContent?key=";

    /**
     * Gets the configured Google API key.
     *
     * @return The Google API key
     */
    public String getGoogleApiKey() {
        return googleApiKey;
    }

    /**
     * Gets the configured Gemini API key.
     *
     * @return The Gemini API key
     */
    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    /**
     * Checks if a valid Gemini API key is configured.
     *
     * @return true if a valid API key is present, false otherwise
     */
    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty() && !geminiApiKey.equals("YOUR_GEMINI_API_KEY_HERE");
    }

    /**
     * Checks if a valid Google API key is configured.
     *
     * @return true if a valid API key is present, false otherwise
     */
    public boolean hasValidGoogleApiKey() {
        return googleApiKey != null && !googleApiKey.trim().isEmpty() && !googleApiKey.equals("YOUR_GOOGLE_API_KEY_HERE");
    }
}
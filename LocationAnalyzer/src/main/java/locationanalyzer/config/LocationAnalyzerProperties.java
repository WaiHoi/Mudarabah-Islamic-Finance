package locationanalyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import lombok.Data;

/**
 * Configuration properties for Location Analyzer service.
 * Contains settings for Google Maps API, analysis parameters, and thresholds.
 */
@Configuration
@ConfigurationProperties(prefix = "location-analyzer")
@Data
public class LocationAnalyzerProperties {

    // Google Maps Configuration
    /** Google Maps API key for authentication */
    private String googleMapsApiKey;
    /** Base URL for Google Maps API */
    private String googleMapsBaseUrl = "https://maps.googleapis.com/maps/api";
    /** Request timeout in seconds */
    private int googleMapsTimeoutSeconds = 30;
    /** Connection timeout in seconds */
    private int googleMapsConnectTimeoutSeconds = 15;
    /** Maximum concurrent connections */
    private int googleMapsMaxConnections = 5;
    /** Connection idle time in seconds */
    private int googleMapsMaxIdleTimeSeconds = 30;
    /** Enable request logging flag */
    private boolean googleMapsEnableRequestLogging = false;

    // WebClient Configuration
    /** Maximum in-memory size for responses (2MB default) */
    private int webClientMaxInMemorySize = 2097152;
    /** Enable WebClient logging */
    private boolean webClientEnableLogging = true;
    /** Maximum retry attempts */
    private int webClientMaxRetries = 3;
    /** Retry delay in seconds */
    private int webClientRetryDelaySeconds = 2;

    // Analysis Configuration
    /** Maximum search radius in kilometers */
    private double maxRadiusKm = 10.0;
    /** Default search radius in kilometers */
    private double defaultRadiusKm = 2.0;
    /** Percentage of employees who eat lunch out (0.6 = 60%) */
    private double mealParticipationRate = 0.6;
    /** Recommended target market share (0.15 = 15%) */
    private double recommendedTargetRate = 0.15;

    // Market Share Targets
    /** Conservative market share estimate (5%) */
    private double conservativeMarketShare = 0.05;
    /** Moderate market share estimate (10%) */
    private double moderateMarketShare = 0.10;
    /** Aggressive market share estimate (20%) */
    private double aggressiveMarketShare = 0.20;

    // Saturation Thresholds
    /** Medium competition saturation threshold (10%) */
    private double mediumSaturationThreshold = 0.1;
    /** High competition saturation threshold (30%) */
    private double highSaturationThreshold = 0.3;

    // Potential Thresholds
    /** Medium market potential threshold (300 employees) */
    private int mediumPotentialThreshold = 300;
    /** High market potential threshold (1000 employees) */
    private int highPotentialThreshold = 1000;

    // Employee Estimates by Building Type
    /** Estimated employees in small office */
    private int smallOfficeEmployees = 15;
    /** Estimated employees in medium office */
    private int mediumOfficeEmployees = 50;
    /** Estimated employees in large office */
    private int largeOfficeEmployees = 200;
    /** Estimated employees in corporate headquarters */
    private int corporateHeadquartersEmployees = 500;
    /** Estimated employees in business center */
    private int businessCenterEmployees = 100;
    /** Estimated employees in coworking space */
    private int coworkingSpaceEmployees = 30;

    // Search Keywords
    /** Comma-separated office search keywords */
    private String officeKeywords = "office,corporate office,business center,coworking space,headquarters,company building,kantor";
    /** Comma-separated food establishment search keywords */
    private String foodKeywords = "restaurant,cafe,catering service,food delivery,warung,rumah makan,fast food,restoran";

    /**
     * Returns office keywords as a list.
     * @return list of office search keywords
     */
    public java.util.List<String> getOfficeKeywordsList() {
        return java.util.Arrays.asList(officeKeywords.split(","));
    }

    /**
     * Returns food keywords as a list.
     * @return list of food establishment search keywords
     */
    public java.util.List<String> getFoodKeywordsList() {
        return java.util.Arrays.asList(foodKeywords.split(","));
    }
}
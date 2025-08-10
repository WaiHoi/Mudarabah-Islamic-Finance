package locationanalyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import lombok.Data;

/**
 * Configuration properties for the Location Analyzer service.
 * All settings are flattened for simplicity and easier management.
 */
@Configuration
@ConfigurationProperties(prefix = "location-analyzer")
@Data
public class LocationAnalyzerProperties {

    // Google Maps Configuration
    private String googleMapsApiKey;
    private String googleMapsBaseUrl = "https://maps.googleapis.com/maps/api";
    private int googleMapsTimeoutSeconds = 30;
    private int googleMapsConnectTimeoutSeconds = 15;
    private int googleMapsMaxConnections = 5;
    private int googleMapsMaxIdleTimeSeconds = 30;
    private boolean googleMapsEnableRequestLogging = false;

    // WebClient Configuration
    private int webClientMaxInMemorySize = 2097152; // 2MB
    private boolean webClientEnableLogging = true;
    private int webClientMaxRetries = 3;
    private int webClientRetryDelaySeconds = 2;

    // Analysis Configuration
    private double maxRadiusKm = 10.0;
    private double defaultRadiusKm = 2.0;
    private double mealParticipationRate = 0.6; // 60% of employees eat lunch out
    private double recommendedTargetRate = 0.15; // 15% for recommended target

    // Market Share Targets
    private double conservativeMarketShare = 0.05; // 5%
    private double moderateMarketShare = 0.10;     // 10%
    private double aggressiveMarketShare = 0.20;   // 20%

    // Saturation Thresholds
    private double mediumSaturationThreshold = 0.1;  // 10% competition density
    private double highSaturationThreshold = 0.3;    // 30% competition density

    // Potential Thresholds
    private int mediumPotentialThreshold = 300;     // 300 employees
    private int highPotentialThreshold = 1000;      // 1000 employees

    // Employee Estimates by Building Type
    private int smallOfficeEmployees = 15;
    private int mediumOfficeEmployees = 50;
    private int largeOfficeEmployees = 200;
    private int corporateHeadquartersEmployees = 500;
    private int businessCenterEmployees = 100;
    private int coworkingSpaceEmployees = 30;

    // Search Keywords (as comma-separated strings for easier configuration)
    private String officeKeywords = "office,corporate office,business center,coworking space,headquarters,company building,kantor";
    private String foodKeywords = "restaurant,cafe,catering service,food delivery,warung,rumah makan,fast food,restoran";

    /**
     * Get office keywords as a list.
     */
    public java.util.List<String> getOfficeKeywordsList() {
        return java.util.Arrays.asList(officeKeywords.split(","));
    }

    /**
     * Get food keywords as a list.
     */
    public java.util.List<String> getFoodKeywordsList() {
        return java.util.Arrays.asList(foodKeywords.split(","));
    }
}
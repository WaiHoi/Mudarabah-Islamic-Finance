package net.lab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Data;

import java.util.Arrays;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "location-analyzer")
@Data
public class LocationAnalyzerProperties {

    private GoogleMaps googleMaps = new GoogleMaps();
    private Analysis analysis = new Analysis();
    private EmployeeEstimates employeeEstimates = new EmployeeEstimates();
    private Search search = new Search();
    private WebClient webClient = new WebClient();  // Added web client configuration

    @Data
    public static class GoogleMaps {
        private String apiKey;
        private String baseUrl = "https://maps.googleapis.com/maps/api";
        private int timeoutSeconds = 30;
        private int connectTimeoutSeconds = 15;  // Added separate connect timeout
        private int maxConnections = 5;          // Added connection pool size
        private int maxIdleTimeSeconds = 30;     // Added idle time
        private boolean enableRequestLogging = false;  // Added logging control
    }

    @Data
    public static class WebClient {
        private int maxInMemorySize = 2097152;  // 2MB in bytes
        private boolean enableLogging = true;
        private boolean enableErrorHandling = true;
        private int maxRetries = 3;
        private int retryDelaySeconds = 2;
    }

    @Data
    public static class Analysis {
        private double maxRadiusKm = 10.0;
        private double defaultRadiusKm = 2.0;
        private double mealParticipationRate = 0.6; // 60% of employees eat lunch out
        private double recommendedTargetRate = 0.15; // 15% for recommended target calculation
        private MarketShareTargets marketShareTargets = new MarketShareTargets();
        private SaturationThresholds saturationThresholds = new SaturationThresholds();
        private PotentialThresholds potentialThresholds = new PotentialThresholds();
    }

    @Data
    public static class MarketShareTargets {
        private double conservative = 0.05; // 5%
        private double moderate = 0.10;     // 10%
        private double aggressive = 0.20;   // 20%
    }

    @Data
    public static class SaturationThresholds {
        private double medium = 0.1;  // 10% competition density
        private double high = 0.3;    // 30% competition density
    }

    @Data
    public static class PotentialThresholds {
        private int medium = 300;     // 300 employees
        private int high = 1000;      // 1000 employees
    }

    @Data
    public static class EmployeeEstimates {
        private int smallOffice = 15;
        private int mediumOffice = 50;
        private int largeOffice = 200;
        private int corporateHeadquarters = 500;
        private int businessCenter = 100;
        private int coworkingSpace = 30;
    }

    @Data
    public static class Search {
        private List<String> officeKeywords = Arrays.asList(
                "office", "corporate office", "business center", "coworking space",
                "headquarters", "company building", "kantor"
        );

        private List<String> foodKeywords = Arrays.asList(
                "restaurant", "cafe", "catering service", "food delivery",
                "warung", "rumah makan", "fast food", "restoran"
        );
    }
}
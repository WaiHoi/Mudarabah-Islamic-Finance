package locationanalyzer.service;

import org.springframework.stereotype.Service;

/**
 * Service for calculating geographic distances between coordinates.
 * Uses the Haversine formula for accurate Earth surface distance calculations.
 */
@Service
public class DistanceCalculationService {

    /** Earth's radius in kilometers */
    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Calculates the distance between two geographic points using Haversine formula.
     *
     * @param lat1 first point latitude
     * @param lng1 first point longitude
     * @param lat2 second point latitude
     * @param lng2 second point longitude
     * @return distance in kilometers
     */
    public double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        // Convert latitude difference to radians
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        // Haversine formula calculation
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLng / 2) * Math.sin(dLng / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Checks if a point is within a specified radius from a center point.
     *
     * @param centerLat center point latitude
     * @param centerLng center point longitude
     * @param pointLat target point latitude
     * @param pointLng target point longitude
     * @param radiusKm radius in kilometers
     * @return true if point is within radius, false otherwise
     */
    public boolean isWithinRadius(double centerLat, double centerLng, double pointLat, double pointLng, double radiusKm) {
        double distance = calculateDistance(centerLat, centerLng, pointLat, pointLng);
        return distance <= radiusKm;
    }
}
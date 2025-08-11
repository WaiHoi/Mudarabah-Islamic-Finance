package locationanalyzer.service.mapper;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.FoodEstablishmentDetail;
import locationanalyzer.dto.GooglePlace;
import locationanalyzer.dto.OfficeDetail;
import locationanalyzer.service.DistanceCalculationService;
import locationanalyzer.util.PlaceClassifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.Collections;
import java.util.List;

/**
 * Mapper for converting Google Places data to application-specific DTOs.
 * Handles transformation and enrichment of place data with business logic.
 */
@Component
@RequiredArgsConstructor
public class PlaceMapper {

    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final PlaceClassifier placeClassifier;

    /**
     * Converts Google Place to OfficeDetail with calculated distance and employee estimates.
     *
     * @param place Google Place object
     * @param centerLat search center latitude
     * @param centerLng search center longitude
     * @return mapped office detail object
     */
    public OfficeDetail toOfficeDetail(GooglePlace place, double centerLat, double centerLng) {
        double placeLat = place.getGeometry().getLocation().getLat();
        double placeLng = place.getGeometry().getLocation().getLng();
        double distance = distanceService.calculateDistance(centerLat, centerLng, placeLat, placeLng);

        int estimatedEmployees = estimateEmployeesByBuildingSize(place);
        String buildingType = placeClassifier.classifyOfficeType(place);

        return new OfficeDetail(
                place.getName() != null ? place.getName() : "Unknown Office",
                place.getFormattedAddress() != null ? place.getFormattedAddress() : "",
                estimatedEmployees,
                buildingType,
                place.getRating(),
                Math.round(distance * 100.0) / 100.0,
                placeLat,
                placeLng
        );
    }

    /**
     * Converts Google Place to FoodEstablishmentDetail with classification and distance.
     *
     * @param place Google Place object
     * @param centerLat search center latitude
     * @param centerLng search center longitude
     * @return mapped food establishment detail object
     */
    public FoodEstablishmentDetail toFoodEstablishmentDetail(GooglePlace place, double centerLat, double centerLng) {
        double placeLat = place.getGeometry().getLocation().getLat();
        double placeLng = place.getGeometry().getLocation().getLng();
        double distance = distanceService.calculateDistance(centerLat, centerLng, placeLat, placeLng);

        String cuisineType = placeClassifier.classifyCuisine(place);
        String establishmentType = placeClassifier.classifyFoodEstablishmentType(place);

        return new FoodEstablishmentDetail(
                place.getName() != null ? place.getName() : "Unknown Restaurant",
                place.getFormattedAddress() != null ? place.getFormattedAddress() : "",
                cuisineType,
                establishmentType,
                place.getRating() != null ? place.getRating() : 0.0,
                place.getPriceLevel() != null ? place.getPriceLevel() : 0,
                Math.round(distance * 100.0) / 100.0,
                placeLat,
                placeLng
        );
    }

    /**
     * Estimates employee count based on building characteristics and name patterns.
     *
     * @param place Google Place object
     * @return estimated number of employees
     */
    private int estimateEmployeesByBuildingSize(GooglePlace place) {
        String name = place.getName() != null ? place.getName().toLowerCase() : "";
        List<String> types = place.getTypes() != null ? place.getTypes() : Collections.emptyList();

        if (name.contains("headquarters") || name.contains("head office") || name.contains("corporate")) {
            return properties.getCorporateHeadquartersEmployees();
        } else if (name.contains("tower") || name.contains("complex") || name.contains("center") || name.contains("plaza")) {
            return properties.getLargeOfficeEmployees();
        } else if (name.contains("coworking") || name.contains("shared") || name.contains("space")) {
            return properties.getCoworkingSpaceEmployees();
        } else if (types.contains("establishment")) {
            return properties.getMediumOfficeEmployees();
        } else {
            return properties.getSmallOfficeEmployees();
        }
    }
}
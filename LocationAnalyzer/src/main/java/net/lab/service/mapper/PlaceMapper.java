package net.lab.service.mapper;

import net.lab.config.LocationAnalyzerProperties;
import net.lab.dto.*;
import net.lab.service.DistanceCalculationService;
import net.lab.util.CuisineClassifier;
import net.lab.util.EstablishmentClassifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PlaceMapper {

    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final CuisineClassifier cuisineClassifier;
    private final EstablishmentClassifier establishmentClassifier;

    public OfficeDetail toOfficeDetail(GooglePlace place, double centerLat, double centerLng) {
        double placeLat = place.getGeometry().getLocation().getLat();
        double placeLng = place.getGeometry().getLocation().getLng();
        double distance = distanceService.calculateDistance(centerLat, centerLng, placeLat, placeLng);

        int estimatedEmployees = estimateEmployeesByBuildingSize(place);
        String buildingType = establishmentClassifier.classifyOfficeType(place);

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

    public FoodEstablishmentDetail toFoodEstablishmentDetail(GooglePlace place, double centerLat, double centerLng) {
        double placeLat = place.getGeometry().getLocation().getLat();
        double placeLng = place.getGeometry().getLocation().getLng();
        double distance = distanceService.calculateDistance(centerLat, centerLng, placeLat, placeLng);

        String cuisineType = cuisineClassifier.determineCuisineType(place);
        String establishmentType = establishmentClassifier.classifyFoodEstablishmentType(place);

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

    private int estimateEmployeesByBuildingSize(GooglePlace place) {
        String name = place.getName() != null ? place.getName().toLowerCase() : "";
        List<String> types = place.getTypes() != null ? place.getTypes() : Collections.emptyList();

        if (name.contains("headquarters") || name.contains("head office") || name.contains("corporate")) {
            return properties.getEmployeeEstimates().getCorporateHeadquarters();
        } else if (name.contains("tower") || name.contains("complex") || name.contains("center") || name.contains("plaza")) {
            return properties.getEmployeeEstimates().getLargeOffice();
        } else if (name.contains("coworking") || name.contains("shared") || name.contains("space")) {
            return properties.getEmployeeEstimates().getCoworkingSpace();
        } else if (types.contains("establishment")) {
            return properties.getEmployeeEstimates().getMediumOffice();
        } else {
            return properties.getEmployeeEstimates().getSmallOffice();
        }
    }
}
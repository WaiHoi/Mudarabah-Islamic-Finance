package net.lab.service.analyzer;

import net.lab.config.LocationAnalyzerProperties;
import net.lab.dto.*;
import net.lab.service.GoogleMapsService;
import net.lab.service.DistanceCalculationService;
import net.lab.service.mapper.PlaceMapper;
import net.lab.util.DuplicateRemover;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class CompetitionAnalyzer {

    private final GoogleMapsService googleMapsService;
    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final PlaceMapper placeMapper;
    private final DuplicateRemover duplicateRemover;

    public Mono<CompetitionAnalysis> findFoodEstablishmentsInRadius(double lat, double lng, double radiusKm) {
        return Flux.fromIterable(properties.getSearch().getFoodKeywords())
                .flatMap(keyword -> googleMapsService.searchNearbyPlaces(lat, lng, radiusKm, keyword, "food"))
                .flatMap(response -> Flux.fromIterable(response.getResults() != null ? response.getResults() : Collections.emptyList()))
                .filter(place -> distanceService.isWithinRadius(lat, lng,
                        place.getGeometry().getLocation().getLat(),
                        place.getGeometry().getLocation().getLng(), radiusKm))
                .map(place -> placeMapper.toFoodEstablishmentDetail(place, lat, lng))
                .collectList()
                .map(duplicateRemover::removeFoodEstablishmentsDuplicates)
                .map(this::buildCompetitionAnalysis);
    }

    private CompetitionAnalysis buildCompetitionAnalysis(List<FoodEstablishmentDetail> foodEstablishments) {
        // FIXED: Return empty CompetitionAnalysis instead of null
        if (foodEstablishments.isEmpty()) {
            return createEmptyCompetitionAnalysis();
        }

        Map<String, CuisineCompetitionData> competitionByCuisine = foodEstablishments.stream()
                .collect(Collectors.groupingBy(FoodEstablishmentDetail::getCuisineType))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> {
                            List<FoodEstablishmentDetail> establishments = entry.getValue();
                            double avgRating = establishments.stream()
                                    .mapToDouble(FoodEstablishmentDetail::getRating)
                                    .filter(rating -> rating > 0)
                                    .average().orElse(0.0);
                            double avgPriceLevel = establishments.stream()
                                    .mapToInt(FoodEstablishmentDetail::getPriceLevel)
                                    .filter(price -> price > 0)
                                    .average().orElse(0.0);

                            Map<String, Integer> types = establishments.stream()
                                    .collect(Collectors.groupingBy(
                                            FoodEstablishmentDetail::getEstablishmentType,
                                            Collectors.summingInt(e -> 1)
                                    ));

                            return new CuisineCompetitionData(
                                    establishments.size(),
                                    Math.round(avgRating * 10.0) / 10.0,
                                    Math.round(avgPriceLevel * 10.0) / 10.0,
                                    types
                            );
                        }
                ));

        return new CompetitionAnalysis(
                foodEstablishments.size(),
                competitionByCuisine,
                foodEstablishments
        );
    }

    // ADDED: Helper method to create empty CompetitionAnalysis
    private CompetitionAnalysis createEmptyCompetitionAnalysis() {
        return new CompetitionAnalysis(
                0,                           // totalFoodEstablishments = 0
                new HashMap<>(),             // empty competitionByCuisine map
                Collections.emptyList()      // empty detailedEstablishments list
        );
    }
}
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class OfficeAnalyzer {

    private final GoogleMapsService googleMapsService;
    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final PlaceMapper placeMapper;
    private final DuplicateRemover duplicateRemover;

    public Mono<OfficeAnalysis> findOfficesInRadius(double lat, double lng, double radiusKm) {
        return Flux.fromIterable(properties.getSearch().getOfficeKeywords())
                .flatMap(keyword -> googleMapsService.searchNearbyPlaces(lat, lng, radiusKm, keyword, "establishment"))
                .flatMap(response -> Flux.fromIterable(response.getResults() != null ? response.getResults() : Collections.emptyList()))
                .filter(place -> distanceService.isWithinRadius(lat, lng,
                        place.getGeometry().getLocation().getLat(),
                        place.getGeometry().getLocation().getLng(), radiusKm))
                .map(place -> placeMapper.toOfficeDetail(place, lat, lng))
                .collectList()
                .map(duplicateRemover::removeOfficesDuplicates)
                .map(this::buildOfficeAnalysis);
    }

    private OfficeAnalysis buildOfficeAnalysis(List<OfficeDetail> offices) {
        int totalOffices = offices.size();
        int totalEmployees = offices.stream()
                .mapToInt(OfficeDetail::getEstimatedEmployees)
                .sum();

        Map<String, OfficeTypeData> officesByType = offices.stream()
                .collect(Collectors.groupingBy(OfficeDetail::getBuildingType))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> new OfficeTypeData(
                                entry.getValue().size(),
                                entry.getValue().stream()
                                        .mapToInt(OfficeDetail::getEstimatedEmployees)
                                        .sum()
                        )
                ));

        return new OfficeAnalysis(totalOffices, totalEmployees, officesByType);
    }
}
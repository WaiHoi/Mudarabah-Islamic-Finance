package locationanalyzer.service.analyzer;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.FoodEstablishmentDetail;
import locationanalyzer.service.GoogleMapsService;
import locationanalyzer.service.DistanceCalculationService;
import locationanalyzer.service.mapper.PlaceMapper;
import locationanalyzer.util.DuplicateRemover;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.Collections;
import java.util.List;

/**
 * Analyzer for finding and processing food establishments in a specified radius.
 * Provides competition analysis by searching for restaurants, cafes, and other food services.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class CompetitionAnalyzer {

    private final GoogleMapsService googleMapsService;
    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final PlaceMapper placeMapper;
    private final DuplicateRemover duplicateRemover;

    /**
     * Finds all food establishments within specified radius from a center point.
     *
     * @param lat center latitude
     * @param lng center longitude
     * @param radiusKm search radius in kilometers
     * @return reactive stream with list of food establishment details
     */
    public Mono<List<FoodEstablishmentDetail>> findFoodEstablishmentsInRadius(double lat, double lng, double radiusKm) {
        return Flux.fromIterable(properties.getFoodKeywordsList())
                .flatMap(keyword -> googleMapsService.searchNearbyPlaces(lat, lng, radiusKm, keyword, "food"))
                .flatMap(response -> Flux.fromIterable(response.getResults() != null ? response.getResults() : Collections.emptyList()))
                .filter(place -> distanceService.isWithinRadius(lat, lng,
                        place.getGeometry().getLocation().getLat(),
                        place.getGeometry().getLocation().getLng(), radiusKm))
                .map(place -> placeMapper.toFoodEstablishmentDetail(place, lat, lng))
                .collectList()
                .map(duplicateRemover::removeFoodEstablishmentsDuplicates);
    }
}
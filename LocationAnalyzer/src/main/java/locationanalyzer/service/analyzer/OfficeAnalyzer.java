package locationanalyzer.service.analyzer;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.OfficeDetail;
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
 * Analyzer for finding and processing office buildings in a specified radius.
 * Searches Google Maps for various office-related keywords and filters results.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OfficeAnalyzer {

    private final GoogleMapsService googleMapsService;
    private final DistanceCalculationService distanceService;
    private final LocationAnalyzerProperties properties;
    private final PlaceMapper placeMapper;
    private final DuplicateRemover duplicateRemover;

    /**
     * Finds all office buildings within specified radius from a center point.
     *
     * @param lat center latitude
     * @param lng center longitude
     * @param radiusKm search radius in kilometers
     * @return reactive stream with list of office details
     */
    public Mono<List<OfficeDetail>> findOfficesInRadius(double lat, double lng, double radiusKm) {
        return Flux.fromIterable(properties.getOfficeKeywordsList())
                .flatMap(keyword -> googleMapsService.searchNearbyPlaces(lat, lng, radiusKm, keyword, "establishment"))
                .flatMap(response -> Flux.fromIterable(response.getResults() != null ? response.getResults() : Collections.emptyList()))
                .filter(place -> distanceService.isWithinRadius(lat, lng,
                        place.getGeometry().getLocation().getLat(),
                        place.getGeometry().getLocation().getLng(), radiusKm))
                .map(place -> placeMapper.toOfficeDetail(place, lat, lng))
                .collectList()
                .map(duplicateRemover::removeOfficesDuplicates);
    }
}
package locationanalyzer.service;

import locationanalyzer.config.LocationAnalyzerProperties;
import locationanalyzer.dto.*;
import locationanalyzer.service.analyzer.OfficeAnalyzer;
import locationanalyzer.service.analyzer.CompetitionAnalyzer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Main service for performing comprehensive location market analysis
@Service
@Slf4j
@RequiredArgsConstructor
public class LocationAnalysisService {

    private final OfficeAnalyzer officeAnalyzer;
    private final CompetitionAnalyzer competitionAnalyzer;
    private final LocationAnalyzerProperties properties;

    // Performs comprehensive location analysis including office and competition data
    public Mono<LocationAnalysisResponse> analyzeLocation(LocationAnalysisRequest request) {
        log.info("Starting location analysis for lat={}, lng={}, radius={}km",
                request.getLatitude(), request.getLongitude(), request.getRadiusKm());

        return officeAnalyzer.findOfficesInRadius(request.getLatitude(), request.getLongitude(), request.getRadiusKm())
                .flatMap(offices -> {
                    if (request.getIncludeCompetition()) {
                        return competitionAnalyzer.findFoodEstablishmentsInRadius(
                                        request.getLatitude(), request.getLongitude(), request.getRadiusKm())
                                .map(foodEstablishments -> buildConsolidatedResponse(request, offices, foodEstablishments));
                    } else {
                        return Mono.just(buildConsolidatedResponse(request, offices, Collections.emptyList()));
                    }
                });
    }

    // Builds comprehensive response by combining office and competition data
    private LocationAnalysisResponse buildConsolidatedResponse(LocationAnalysisRequest request,
                                                               List<OfficeDetail> offices,
                                                               List<FoodEstablishmentDetail> foodEstablishments) {

        int totalOffices = offices.size();
        int totalEmployees = offices.stream().mapToInt(OfficeDetail::getEstimatedEmployees).sum();

        Map<String, OfficeTypeData> officesByType = calculateOfficeTypeData(offices);

        int dailyMealDemand = (int) (totalEmployees * properties.getMealParticipationRate());
        int potentialLow = (int) (totalEmployees * properties.getConservativeMarketShare());
        int potentialMedium = (int) (totalEmployees * properties.getModerateMarketShare());
        int potentialHigh = (int) (totalEmployees * properties.getAggressiveMarketShare());

        double competitionDensity = totalOffices > 0 ? (double) foodEstablishments.size() / totalOffices : 0;
        double employeesPerOffice = totalOffices > 0 ? (double) totalEmployees / totalOffices : 0;

        Map<String, CuisineCompetitionData> competitionByCuisine = calculateCompetitionData(foodEstablishments);

        String marketSaturation = determineMarketSaturation(competitionDensity);
        String marketPotential = determineMarketPotential(totalEmployees);
        int recommendedTarget = Math.min(potentialMedium, (int) (totalEmployees * properties.getRecommendedTargetRate()));

        return new LocationAnalysisResponse(
                request.getLatitude(),
                request.getLongitude(),
                request.getRadiusKm(),
                totalOffices,
                totalEmployees,
                officesByType,
                offices,
                dailyMealDemand,
                potentialLow,
                potentialMedium,
                potentialHigh,
                Math.round(competitionDensity * 100.0) / 100.0,
                Math.round(employeesPerOffice * 10.0) / 10.0,
                foodEstablishments.size(),
                competitionByCuisine,
                foodEstablishments,
                marketSaturation,
                marketPotential,
                recommendedTarget
        );
    }

    // Calculates office data grouped by building type
    private Map<String, OfficeTypeData> calculateOfficeTypeData(List<OfficeDetail> offices) {
        return offices.stream()
                .collect(Collectors.groupingBy(OfficeDetail::getBuildingType))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> new OfficeTypeData(
                                entry.getValue().size(),
                                entry.getValue().stream().mapToInt(OfficeDetail::getEstimatedEmployees).sum()
                        )
                ));
    }

    // Calculates competition analysis data grouped by cuisine type
    private Map<String, CuisineCompetitionData> calculateCompetitionData(List<FoodEstablishmentDetail> foodEstablishments) {
        return foodEstablishments.stream()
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
    }

    // Determines market saturation level based on competition density
    private String determineMarketSaturation(double competitionDensity) {
        if (competitionDensity > properties.getHighSaturationThreshold()) {
            return "High";
        } else if (competitionDensity > properties.getMediumSaturationThreshold()) {
            return "Medium";
        } else {
            return "Low";
        }
    }

    // Determines market potential level based on total employee count
    private String determineMarketPotential(int totalEmployees) {
        if (totalEmployees > properties.getHighPotentialThreshold()) {
            return "High";
        } else if (totalEmployees > properties.getMediumPotentialThreshold()) {
            return "Medium";
        } else {
            return "Low";
        }
    }
}
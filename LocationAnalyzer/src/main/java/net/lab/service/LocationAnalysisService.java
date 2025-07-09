package net.lab.service;

import net.lab.dto.*;
import net.lab.service.analyzer.OfficeAnalyzer;
import net.lab.service.analyzer.CompetitionAnalyzer;
import net.lab.service.analyzer.MarketAnalyzer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocationAnalysisService {

    private final OfficeAnalyzer officeAnalyzer;
    private final CompetitionAnalyzer competitionAnalyzer;
    private final MarketAnalyzer marketAnalyzer;

    public Mono<LocationAnalysisResponse> analyzeLocation(LocationAnalysisRequest request) {
        log.info("Starting location analysis for lat={}, lng={}, radius={}km",
                request.getLatitude(), request.getLongitude(), request.getRadiusKm());

        return officeAnalyzer.findOfficesInRadius(request.getLatitude(), request.getLongitude(), request.getRadiusKm())
                .flatMap(officeAnalysis -> {
                    if (request.getIncludeCompetition()) {
                        return competitionAnalyzer.findFoodEstablishmentsInRadius(
                                        request.getLatitude(), request.getLongitude(), request.getRadiusKm())
                                .map(competitionAnalysis -> buildResponse(request, officeAnalysis, competitionAnalysis));
                    } else {
                        return Mono.just(buildResponse(request, officeAnalysis, null));
                    }
                });
    }

    private LocationAnalysisResponse buildResponse(LocationAnalysisRequest request,
                                                   OfficeAnalysis officeAnalysis,
                                                   CompetitionAnalysis competitionAnalysis) {

        LocationInfo locationInfo = new LocationInfo(
                request.getLatitude(),
                request.getLongitude(),
                request.getRadiusKm()
        );

        MarketMetrics marketMetrics = marketAnalyzer.calculateMarketMetrics(
                officeAnalysis,
                competitionAnalysis
        );

        RiskAssessment riskAssessment = marketAnalyzer.assessRisk(
                officeAnalysis,
                competitionAnalysis,
                marketMetrics
        );

        return new LocationAnalysisResponse(
                locationInfo,
                officeAnalysis,
                marketMetrics,
                competitionAnalysis,
                riskAssessment
        );
    }
}
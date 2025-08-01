package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

/**
 * Comprehensive location analysis response containing all market data and recommendations.
 * Consolidates office analysis, market metrics, competition data, and risk assessment.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationAnalysisResponse {

    // Location Info
    private Double latitude;
    private Double longitude;
    private Double radiusKm;

    // Office Analysis
    private Integer totalOffices;
    private Integer totalEstimatedEmployees;
    private Map<String, OfficeTypeData> officesByType;
    private List<OfficeDetail> officeDetails;

    // Market Metrics
    private Integer estimatedDailyMealDemand;
    private Integer potentialMarketSizeLow;
    private Integer potentialMarketSizeMedium;
    private Integer potentialMarketSizeHigh;
    private Double competitionDensity;
    private Double employeesPerOffice;

    // Competition Analysis
    private Integer totalFoodEstablishments;
    private Map<String, CuisineCompetitionData> competitionByCuisine;
    private List<FoodEstablishmentDetail> foodEstablishments;

    // Risk Assessment
    private String marketSaturation; // "Low", "Medium", "High"
    private String marketPotential;  // "Low", "Medium", "High"
    private Integer recommendedDailyTarget;
}
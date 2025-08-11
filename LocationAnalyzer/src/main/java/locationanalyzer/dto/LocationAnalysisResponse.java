package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

/**
 * Comprehensive location analysis response with market data and recommendations.
 * Contains office analysis, market metrics, competition data, and risk assessment.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationAnalysisResponse {

    // Location Info
    /** Search center latitude */
    private Double latitude;
    /** Search center longitude */
    private Double longitude;
    /** Search radius in kilometers */
    private Double radiusKm;

    // Office Analysis
    /** Total number of offices found */
    private Integer totalOffices;
    /** Total estimated employees across all offices */
    private Integer totalEstimatedEmployees;
    /** Office breakdown by building type */
    private Map<String, OfficeTypeData> officesByType;
    /** Detailed information for each office */
    private List<OfficeDetail> officeDetails;

    // Market Metrics
    /** Estimated daily meal demand from all employees */
    private Integer estimatedDailyMealDemand;
    /** Conservative market potential (5% market share) */
    private Integer potentialMarketSizeLow;
    /** Moderate market potential (10% market share) */
    private Integer potentialMarketSizeMedium;
    /** Aggressive market potential (20% market share) */
    private Integer potentialMarketSizeHigh;
    /** Competition density ratio (food establishments per office) */
    private Double competitionDensity;
    /** Average employees per office */
    private Double employeesPerOffice;

    // Competition Analysis
    /** Total food establishments found */
    private Integer totalFoodEstablishments;
    /** Competition data grouped by cuisine type */
    private Map<String, CuisineCompetitionData> competitionByCuisine;
    /** Detailed information for each food establishment */
    private List<FoodEstablishmentDetail> foodEstablishments;

    // Risk Assessment
    /** Market saturation level: "Low", "Medium", "High" */
    private String marketSaturation;
    /** Market potential level: "Low", "Medium", "High" */
    private String marketPotential;
    /** Recommended daily customer target */
    private Integer recommendedDailyTarget;
}
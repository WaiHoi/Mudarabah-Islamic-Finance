package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

// Comprehensive location analysis response with market data and recommendations
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Complete location analysis results")
public class LocationAnalysisResponse {

    @Schema(description = "Search center latitude")
    private Double latitude;

    @Schema(description = "Search center longitude")
    private Double longitude;

    @Schema(description = "Search radius in kilometers")
    private Double radiusKm;

    @Schema(description = "Total number of offices found")
    private Integer totalOffices;

    @Schema(description = "Total estimated employees across all offices")
    private Integer totalEstimatedEmployees;

    @Schema(description = "Office breakdown by building type")
    private Map<String, OfficeTypeData> officesByType;

    @Schema(description = "Detailed information for each office")
    private List<OfficeDetail> officeDetails;

    @Schema(description = "Estimated daily meal demand from all employees")
    private Integer estimatedDailyMealDemand;

    @Schema(description = "Conservative market potential (5% market share)")
    private Integer potentialMarketSizeLow;

    @Schema(description = "Moderate market potential (10% market share)")
    private Integer potentialMarketSizeMedium;

    @Schema(description = "Aggressive market potential (20% market share)")
    private Integer potentialMarketSizeHigh;

    @Schema(description = "Competition density ratio (food establishments per office)")
    private Double competitionDensity;

    @Schema(description = "Average employees per office")
    private Double employeesPerOffice;

    @Schema(description = "Total food establishments found")
    private Integer totalFoodEstablishments;

    @Schema(description = "Competition data grouped by cuisine type")
    private Map<String, CuisineCompetitionData> competitionByCuisine;

    @Schema(description = "Detailed information for each food establishment")
    private List<FoodEstablishmentDetail> foodEstablishments;

    @Schema(description = "Market saturation level", allowableValues = {"Low", "Medium", "High"})
    private String marketSaturation;

    @Schema(description = "Market potential level", allowableValues = {"Low", "Medium", "High"})
    private String marketPotential;

    @Schema(description = "Recommended daily customer target")
    private Integer recommendedDailyTarget;
}
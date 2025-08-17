package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

// Detailed information about a specific office building
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Office building details")
public class OfficeDetail {
    @Schema(description = "Office or building name")
    private String name;

    @Schema(description = "Full address")
    private String address;

    @Schema(description = "Estimated number of employees")
    private Integer estimatedEmployees;

    @Schema(description = "Building type classification")
    private String buildingType;

    @Schema(description = "Google rating (0.0-5.0)")
    private Double rating;

    @Schema(description = "Distance from search center in km")
    private Double distanceKm;

    @Schema(description = "Office latitude coordinate")
    private Double latitude;

    @Schema(description = "Office longitude coordinate")
    private Double longitude;
}
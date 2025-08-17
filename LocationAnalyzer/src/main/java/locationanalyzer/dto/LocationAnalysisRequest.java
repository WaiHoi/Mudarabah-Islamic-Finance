package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

// Request DTO for location analysis containing coordinates and search parameters
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Location analysis request parameters")
public class LocationAnalysisRequest {

    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    @Schema(description = "Latitude coordinate", example = "-6.2088", minimum = "-90", maximum = "90")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    @Schema(description = "Longitude coordinate", example = "106.8456", minimum = "-180", maximum = "180")
    private Double longitude;

    @NotNull(message = "Radius is required")
    @DecimalMin(value = "0.1", message = "Radius must be at least 0.1km")
    @DecimalMax(value = "10.0", message = "Radius cannot exceed 10km")
    @Schema(description = "Search radius in kilometers", example = "2.0", minimum = "0.1", maximum = "10.0")
    private Double radiusKm;

    @Schema(description = "Whether to include competition analysis", example = "true")
    private Boolean includeCompetition = true;
}
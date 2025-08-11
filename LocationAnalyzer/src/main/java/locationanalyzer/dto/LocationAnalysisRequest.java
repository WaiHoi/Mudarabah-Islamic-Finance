package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.*;

/**
 * Request DTO for location analysis containing coordinates and search parameters.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationAnalysisRequest {

    /** Latitude coordinate (-90 to 90) */
    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private Double latitude;

    /** Longitude coordinate (-180 to 180) */
    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private Double longitude;

    /** Search radius in kilometers (0.1 to 10.0) */
    @NotNull(message = "Radius is required")
    @DecimalMin(value = "0.1", message = "Radius must be at least 0.1km")
    @DecimalMax(value = "10.0", message = "Radius cannot exceed 10km")
    private Double radiusKm;

    /** Whether to include competition analysis in results */
    private Boolean includeCompetition = true;
}
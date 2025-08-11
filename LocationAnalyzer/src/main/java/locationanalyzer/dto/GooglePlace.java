package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * Individual place object from Google Maps Places API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GooglePlace {
    /** Unique Google place identifier */
    private String placeId;
    /** Place name */
    private String name;
    /** Human-readable address */
    private String formattedAddress;
    /** Geographic location data */
    private GoogleGeometry geometry;
    /** List of place types (restaurant, office, etc.) */
    private List<String> types;
    /** Average user rating (0.0-5.0) */
    private Double rating;
    /** Price level indicator (1-4, 4 being most expensive) */
    private Integer priceLevel;
    /** Current business status (OPERATIONAL, CLOSED_TEMPORARILY, etc.) */
    private String businessStatus;
}
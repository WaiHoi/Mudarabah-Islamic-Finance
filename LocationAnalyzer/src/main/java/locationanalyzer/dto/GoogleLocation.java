package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Latitude and longitude coordinates from Google Maps.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoogleLocation {
    /** Latitude coordinate */
    private Double lat;
    /** Longitude coordinate */
    private Double lng;
}
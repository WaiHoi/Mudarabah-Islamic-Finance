package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Geographic location container for Google Places.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoogleGeometry {
    /** Latitude and longitude coordinates */
    private GoogleLocation location;
}
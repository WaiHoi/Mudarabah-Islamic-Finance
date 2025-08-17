package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Latitude and longitude coordinates from Google Maps
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoogleLocation {
    private Double lat;
    private Double lng;
}
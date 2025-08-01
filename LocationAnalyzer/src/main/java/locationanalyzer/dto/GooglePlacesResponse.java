package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// Google Maps API DTOs
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GooglePlacesResponse {
    private List<GooglePlace> results;
    private String status;
    private String nextPageToken;
}

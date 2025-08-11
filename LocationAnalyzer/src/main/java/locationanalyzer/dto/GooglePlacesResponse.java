package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * Response DTO for Google Maps Places API search results.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GooglePlacesResponse {
    /** List of places returned by the API */
    private List<GooglePlace> results;
    /** API response status (OK, ZERO_RESULTS, etc.) */
    private String status;
    /** Token for pagination to get next set of results */
    private String nextPageToken;
}
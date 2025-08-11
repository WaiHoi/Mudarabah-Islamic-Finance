package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

/**
 * Competition analysis data for a specific cuisine type.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CuisineCompetitionData {
    /** Number of establishments serving this cuisine */
    private Integer count;
    /** Average rating for this cuisine type */
    private Double avgRating;
    /** Average price level for this cuisine type */
    private Double avgPriceLevel;
    /** Breakdown by establishment types (restaurant, cafe, etc.) */
    private Map<String, Integer> types;
}
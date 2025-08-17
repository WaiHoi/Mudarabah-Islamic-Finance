package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

// Competition analysis data for a specific cuisine type
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CuisineCompetitionData {
    private Integer count;
    private Double avgRating;
    private Double avgPriceLevel;
    private Map<String, Integer> types;
}
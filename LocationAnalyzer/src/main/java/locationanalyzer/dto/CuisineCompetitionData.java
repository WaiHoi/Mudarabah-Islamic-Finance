package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CuisineCompetitionData {
    private Integer count;
    private Double avgRating;
    private Double avgPriceLevel;
    private Map<String, Integer> types;
}

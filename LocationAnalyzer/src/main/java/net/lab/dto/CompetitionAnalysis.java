package net.lab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompetitionAnalysis {
    private Integer totalFoodEstablishments;
    private Map<String, CuisineCompetitionData> competitionByCuisine;
    private List<FoodEstablishmentDetail> detailedEstablishments;
}

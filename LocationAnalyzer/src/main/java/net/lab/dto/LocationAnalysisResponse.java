package net.lab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationAnalysisResponse {
    private LocationInfo location;
    private OfficeAnalysis officeAnalysis;
    private MarketMetrics marketMetrics;
    private CompetitionAnalysis competitionAnalysis;
    private RiskAssessment riskAssessment;
}


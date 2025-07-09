package net.lab.service.analyzer;

import net.lab.config.LocationAnalyzerProperties;
import net.lab.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MarketAnalyzer {

    private final LocationAnalyzerProperties properties;

    public MarketMetrics calculateMarketMetrics(OfficeAnalysis officeAnalysis, CompetitionAnalysis competitionAnalysis) {
        int totalEmployees = officeAnalysis.getTotalEstimatedEmployees();
        int totalOffices = officeAnalysis.getTotalOffices();
        int totalFoodEstablishments = competitionAnalysis != null ? competitionAnalysis.getTotalFoodEstablishments() : 0;

        int dailyMealDemand = (int) (totalEmployees * properties.getAnalysis().getMealParticipationRate());
        int potentialLow = (int) (totalEmployees * properties.getAnalysis().getMarketShareTargets().getConservative());
        int potentialMedium = (int) (totalEmployees * properties.getAnalysis().getMarketShareTargets().getModerate());
        int potentialHigh = (int) (totalEmployees * properties.getAnalysis().getMarketShareTargets().getAggressive());

        double competitionDensity = totalOffices > 0 ? (double) totalFoodEstablishments / totalOffices : 0;
        double employeesPerOffice = totalOffices > 0 ? (double) totalEmployees / totalOffices : 0;

        return new MarketMetrics(
                dailyMealDemand,
                potentialLow,
                potentialMedium,
                potentialHigh,
                Math.round(competitionDensity * 100.0) / 100.0,
                Math.round(employeesPerOffice * 10.0) / 10.0
        );
    }

    public RiskAssessment assessRisk(OfficeAnalysis officeAnalysis,
                                     CompetitionAnalysis competitionAnalysis,
                                     MarketMetrics marketMetrics) {

        int totalEmployees = officeAnalysis.getTotalEstimatedEmployees();
        double competitionDensity = marketMetrics.getCompetitionDensity();

        String marketSaturation = determineMarketSaturation(competitionDensity);
        String marketPotential = determineMarketPotential(totalEmployees);
        int recommendedTarget = Math.min(
                marketMetrics.getPotentialMarketSizeMedium(),
                (int) (totalEmployees * properties.getAnalysis().getRecommendedTargetRate())
        );

        return new RiskAssessment(marketSaturation, marketPotential, recommendedTarget);
    }

    private String determineMarketSaturation(double competitionDensity) {
        if (competitionDensity > properties.getAnalysis().getSaturationThresholds().getHigh()) {
            return "High";
        } else if (competitionDensity > properties.getAnalysis().getSaturationThresholds().getMedium()) {
            return "Medium";
        } else {
            return "Low";
        }
    }

    private String determineMarketPotential(int totalEmployees) {
        if (totalEmployees > properties.getAnalysis().getPotentialThresholds().getHigh()) {
            return "High";
        } else if (totalEmployees > properties.getAnalysis().getPotentialThresholds().getMedium()) {
            return "Medium";
        } else {
            return "Low";
        }
    }
}
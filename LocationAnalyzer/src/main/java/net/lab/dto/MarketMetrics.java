package net.lab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarketMetrics {
    private Integer estimatedDailyMealDemand;
    private Integer potentialMarketSizeLow;
    private Integer potentialMarketSizeMedium;
    private Integer potentialMarketSizeHigh;
    private Double competitionDensity;
    private Double employeesPerOffice;
}

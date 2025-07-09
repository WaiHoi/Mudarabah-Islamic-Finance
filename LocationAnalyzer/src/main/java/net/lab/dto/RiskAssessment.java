package net.lab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessment {
    private String marketSaturation; // "Low", "Medium", "High"
    private String marketPotential;  // "Low", "Medium", "High"
    private Integer recommendedDailyTarget;
}

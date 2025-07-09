package net.lab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeAnalysis {
    private Integer totalOffices;
    private Integer totalEstimatedEmployees;
    private Map<String, OfficeTypeData> officesByType;
}

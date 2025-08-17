package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Aggregate data for a specific office building type
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeTypeData {
    private Integer count;
    private Integer totalEmployees;
}
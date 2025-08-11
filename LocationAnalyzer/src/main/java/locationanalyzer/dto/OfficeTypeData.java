package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Aggregate data for a specific office building type.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeTypeData {
    /** Number of offices of this type */
    private Integer count;
    /** Total employees across all offices of this type */
    private Integer totalEmployees;
}
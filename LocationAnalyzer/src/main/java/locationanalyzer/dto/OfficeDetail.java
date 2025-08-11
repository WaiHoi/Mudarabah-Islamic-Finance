package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detailed information about a specific office building.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeDetail {
    /** Office or building name */
    private String name;
    /** Full address */
    private String address;
    /** Estimated number of employees */
    private Integer estimatedEmployees;
    /** Building type classification */
    private String buildingType;
    /** Google rating (0.0-5.0) */
    private Double rating;
    /** Distance from search center in km */
    private Double distanceKm;
    /** Office latitude coordinate */
    private Double latitude;
    /** Office longitude coordinate */
    private Double longitude;
}
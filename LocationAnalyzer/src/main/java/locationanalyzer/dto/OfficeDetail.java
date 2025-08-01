package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeDetail {
    private String name;
    private String address;
    private Integer estimatedEmployees;
    private String buildingType;
    private Double rating;
    private Double distanceKm;
    private Double latitude;
    private Double longitude;
}

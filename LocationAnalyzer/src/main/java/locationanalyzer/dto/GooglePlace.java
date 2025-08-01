package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GooglePlace {
    private String placeId;
    private String name;
    private String formattedAddress;
    private GoogleGeometry geometry;
    private List<String> types;
    private Double rating;
    private Integer priceLevel;
    private String businessStatus;
}

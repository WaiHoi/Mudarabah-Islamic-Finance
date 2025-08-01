package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FoodEstablishmentDetail {
    private String name;
    private String address;
    private String cuisineType;
    private String establishmentType;
    private Double rating;
    private Integer priceLevel;
    private Double distanceKm;
    private Double latitude;
    private Double longitude;
}

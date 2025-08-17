package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

// Detailed information about a specific food establishment
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Food establishment details")
public class FoodEstablishmentDetail {
    @Schema(description = "Restaurant or establishment name")
    private String name;

    @Schema(description = "Full address")
    private String address;

    @Schema(description = "Cuisine type classification")
    private String cuisineType;

    @Schema(description = "Establishment type")
    private String establishmentType;

    @Schema(description = "Google rating (0.0-5.0)")
    private Double rating;

    @Schema(description = "Price level (1-4, where 4 is most expensive)")
    private Integer priceLevel;

    @Schema(description = "Distance from search center in km")
    private Double distanceKm;

    @Schema(description = "Establishment latitude coordinate")
    private Double latitude;

    @Schema(description = "Establishment longitude coordinate")
    private Double longitude;
}
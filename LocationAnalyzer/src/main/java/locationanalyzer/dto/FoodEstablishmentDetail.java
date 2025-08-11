package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detailed information about a specific food establishment.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FoodEstablishmentDetail {
    /** Restaurant or establishment name */
    private String name;
    /** Full address */
    private String address;
    /** Cuisine type classification */
    private String cuisineType;
    /** Establishment type (restaurant, cafe, etc.) */
    private String establishmentType;
    /** Google rating (0.0-5.0) */
    private Double rating;
    /** Price level (1-4, where 4 is most expensive) */
    private Integer priceLevel;
    /** Distance from search center in km */
    private Double distanceKm;
    /** Establishment latitude coordinate */
    private Double latitude;
    /** Establishment longitude coordinate */
    private Double longitude;
}
package net.lab.products.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data // Generates getters, setters, equals, hashCode, toString
@NoArgsConstructor // Generates a no-argument constructor
@AllArgsConstructor // Generates a constructor with all fields as arguments
public class Shop {
    private String oldID; // You might not need all fields, just city and name for display
    private String id;
    private String ttsSellerID;
    private String name;
    private String url;
    private String city;

    // Note: If you only need `name` and `city`, you can remove the other fields
    // to keep the DTO smaller and cleaner, as long as your JSON parsing works.
}
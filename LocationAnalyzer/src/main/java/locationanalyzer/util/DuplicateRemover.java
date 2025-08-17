package locationanalyzer.util;

import locationanalyzer.dto.FoodEstablishmentDetail;
import locationanalyzer.dto.OfficeDetail;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// Utility for removing duplicate entries from place collections
@Component
public class DuplicateRemover {

    private static final String COORDINATE_FORMAT = "%.4f,%.4f";

    // Removes duplicate offices based on coordinate proximity
    public List<OfficeDetail> removeOfficesDuplicates(List<OfficeDetail> offices) {
        return removeDuplicates(offices, office ->
                String.format(COORDINATE_FORMAT, office.getLatitude(), office.getLongitude()));
    }

    // Removes duplicate food establishments based on coordinate proximity
    public List<FoodEstablishmentDetail> removeFoodEstablishmentsDuplicates(List<FoodEstablishmentDetail> establishments) {
        return removeDuplicates(establishments, establishment ->
                String.format(COORDINATE_FORMAT, establishment.getLatitude(), establishment.getLongitude()));
    }

    // Generic method for removing duplicates based on a key extraction function
    private <T> List<T> removeDuplicates(List<T> items, Function<T, String> keyExtractor) {
        Map<String, T> uniqueItems = new LinkedHashMap<>();

        for (T item : items) {
            String key = keyExtractor.apply(item);
            if (!uniqueItems.containsKey(key)) {
                uniqueItems.put(key, item);
            }
        }

        return new ArrayList<>(uniqueItems.values());
    }
}
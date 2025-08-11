package locationanalyzer.util;

import locationanalyzer.dto.FoodEstablishmentDetail;
import locationanalyzer.dto.OfficeDetail;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Utility for removing duplicate entries from place collections.
 * Uses coordinate-based deduplication to identify same locations.
 */
@Component
public class DuplicateRemover {

    /** Coordinate formatting pattern for duplicate detection */
    private static final String COORDINATE_FORMAT = "%.4f,%.4f";

    /**
     * Removes duplicate offices based on coordinate proximity.
     *
     * @param offices list of office details
     * @return deduplicated list of offices
     */
    public List<OfficeDetail> removeOfficesDuplicates(List<OfficeDetail> offices) {
        return removeDuplicates(offices, office ->
                String.format(COORDINATE_FORMAT, office.getLatitude(), office.getLongitude()));
    }

    /**
     * Removes duplicate food establishments based on coordinate proximity.
     *
     * @param establishments list of food establishment details
     * @return deduplicated list of food establishments
     */
    public List<FoodEstablishmentDetail> removeFoodEstablishmentsDuplicates(List<FoodEstablishmentDetail> establishments) {
        return removeDuplicates(establishments, establishment ->
                String.format(COORDINATE_FORMAT, establishment.getLatitude(), establishment.getLongitude()));
    }

    /**
     * Generic method for removing duplicates based on a key extraction function.
     *
     * @param items list of items to deduplicate
     * @param keyExtractor function to extract unique key from each item
     * @return deduplicated list maintaining original order
     */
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
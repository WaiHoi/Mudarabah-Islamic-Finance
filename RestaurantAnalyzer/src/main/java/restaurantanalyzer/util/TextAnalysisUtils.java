package restaurantanalyzer.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Utility class for text analysis and field extraction operations
public class TextAnalysisUtils {

    // Extracts a specific field value from a formatted response text
    public static String extractField(String response, String fieldName, String defaultValue) {
        if (response == null || fieldName == null) {
            return defaultValue;
        }

        Pattern pattern = Pattern.compile(fieldName + ":\\s*(.+?)(?=\\n[A-Z]+:|$)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        return matcher.find() ? matcher.group(1).trim() : defaultValue;
    }
}
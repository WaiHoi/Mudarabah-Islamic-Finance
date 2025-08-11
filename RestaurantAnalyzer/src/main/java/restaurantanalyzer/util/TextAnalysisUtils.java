package restaurantanalyzer.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for text analysis and field extraction operations.
 * Provides methods for parsing structured text responses from AI services.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class TextAnalysisUtils {

    /**
     * Extracts a specific field value from a formatted response text.
     * Expects the response to have fields in the format "FIELD_NAME: value".
     * Stops extraction at the next field or end of text.
     *
     * @param response The formatted response text to parse
     * @param fieldName The name of the field to extract (case-insensitive)
     * @param defaultValue The default value to return if field is not found
     * @return The extracted field value trimmed of whitespace, or the default value
     */
    public static String extractField(String response, String fieldName, String defaultValue) {
        if (response == null || fieldName == null) {
            return defaultValue;
        }

        Pattern pattern = Pattern.compile(fieldName + ":\\s*(.+?)(?=\\n[A-Z]+:|$)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        return matcher.find() ? matcher.group(1).trim() : defaultValue;
    }
}
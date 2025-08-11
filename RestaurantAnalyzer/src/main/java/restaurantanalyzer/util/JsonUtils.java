package restaurantanalyzer.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for JSON parsing and extraction operations.
 * Provides methods for extracting specific fields from JSON responses
 * and handling JSON formatting tasks.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class JsonUtils {

    /**
     * Extracts a string value from a JSON response by field name.
     *
     * @param json The JSON string to parse
     * @param fieldName The name of the field to extract
     * @param defaultValue The default value to return if field is not found
     * @return The extracted string value or the default value
     */
    public static String extractJsonString(String json, String fieldName, String defaultValue) {
        if (json == null || fieldName == null) return defaultValue;

        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : defaultValue;
    }

    /**
     * Extracts a double value from a JSON response by field name.
     *
     * @param json The JSON string to parse
     * @param fieldName The name of the field to extract
     * @param defaultValue The default value to return if field is not found or invalid
     * @return The extracted double value or the default value
     */
    public static double extractJsonDouble(String json, String fieldName, double defaultValue) {
        if (json == null || fieldName == null) return defaultValue;

        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*([0-9.]+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            try {
                return Double.parseDouble(matcher.group(1));
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    /**
     * Extracts an integer value from a JSON response by field name.
     *
     * @param json The JSON string to parse
     * @param fieldName The name of the field to extract
     * @param defaultValue The default value to return if field is not found or invalid
     * @return The extracted integer value or the default value
     */
    public static int extractJsonInt(String json, String fieldName, int defaultValue) {
        if (json == null || fieldName == null) return defaultValue;

        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*([0-9]+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    /**
     * Extracts the editorial summary from a Google Places API JSON response.
     * The editorial summary is nested within an object structure.
     *
     * @param json The JSON response from Google Places API
     * @return The editorial summary text or null if not found
     */
    public static String extractEditorialSummary(String json) {
        if (json == null) return null;

        Pattern pattern = Pattern.compile("\"editorial_summary\"\\s*:\\s*\\{[^}]*\"overview\"\\s*:\\s*\"([^\"]*)\"", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * Extracts opening hours from a Google Places API JSON response.
     * Parses the weekday_text array to get human-readable opening hours.
     *
     * @param json The JSON response from Google Places API
     * @return List of opening hours strings for each day of the week
     */
    public static List<String> extractOpeningHours(String json) {
        List<String> hours = new ArrayList<>();
        if (json == null) return hours;

        Pattern hoursPattern = Pattern.compile("\"weekday_text\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
        Matcher hoursMatcher = hoursPattern.matcher(json);

        if (hoursMatcher.find()) {
            String hoursText = hoursMatcher.group(1);
            Pattern dayPattern = Pattern.compile("\"([^\"]*)\"");
            Matcher dayMatcher = dayPattern.matcher(hoursText);

            while (dayMatcher.find()) {
                hours.add(dayMatcher.group(1));
            }
        }

        return hours;
    }

    /**
     * Extracts the text content from a Gemini AI API JSON response.
     * Handles the nested structure of Gemini API responses and unescapes JSON strings.
     *
     * @param jsonResponse The JSON response from Gemini AI API
     * @return The extracted text content or an error message
     */
    public static String extractTextFromGeminiResponse(String jsonResponse) {
        if (jsonResponse == null) return "Error: No response from Gemini API.";

        Pattern pattern = Pattern.compile("\"text\"\\s*:\\s*\"(.*?)\"(?=,|\\})", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(jsonResponse);

        if (matcher.find()) {
            String rawText = matcher.group(1);
            return rawText.replace("\\n", "\n")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\t", "\t")
                    .replace("\\r", "");
        }

        return "Error: Could not extract text from Gemini API response.";
    }

    /**
     * Escapes special characters in text for safe inclusion in JSON strings.
     * Handles backslashes, quotes, newlines, carriage returns, and tabs.
     *
     * @param text The text to escape
     * @return The escaped text safe for JSON inclusion
     */
    public static String escapeJson(String text) {
        if (text == null) return "";

        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
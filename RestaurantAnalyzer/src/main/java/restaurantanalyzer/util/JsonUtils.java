package restaurantanalyzer.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonUtils {

    public static String extractJsonString(String json, String fieldName, String defaultValue) {
        if (json == null || fieldName == null) return defaultValue;

        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : defaultValue;
    }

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

    public static String extractEditorialSummary(String json) {
        if (json == null) return null;

        Pattern pattern = Pattern.compile("\"editorial_summary\"\\s*:\\s*\\{[^}]*\"overview\"\\s*:\\s*\"([^\"]*)\"", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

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

    public static String escapeJson(String text) {
        if (text == null) return "";

        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
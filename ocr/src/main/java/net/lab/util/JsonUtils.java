package net.lab.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class JsonUtils {

    private static final Logger logger = LoggerFactory.getLogger(JsonUtils.class);
    private static final String JSON_CODE_BLOCK_PREFIX = "```json";
    private static final String CODE_BLOCK_PREFIX = "```";
    private static final String CODE_BLOCK_SUFFIX = "```";

    /**
     * Escapes a string for safe inclusion as a JSON string value.
     * Handles common special characters and null values.
     *
     * @param text The input string to escape.
     * @return The escaped string, or empty string if input is null.
     */
    public static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("\b", "\\b")
                .replace("\f", "\\f");
    }

    /**
     * Extracts the primary text content from a Gemini API JSON response.
     * Navigates the nested structure: candidates[0].content.parts[0].text
     *
     * @param jsonResponse The raw JSON response string from Gemini.
     * @param objectMapper The Jackson ObjectMapper instance.
     * @return The extracted text, or null if not found or an error occurs.
     * @throws IOException If there's an error parsing the JSON.
     */
    public static String extractTextFromGeminiResponse(String jsonResponse, ObjectMapper objectMapper) throws IOException {
        if (jsonResponse == null || jsonResponse.trim().isEmpty()) {
            logger.warn("JSON response is null or empty");
            return null;
        }

        try {
            JsonNode rootNode = objectMapper.readTree(jsonResponse);

            // Navigate to the text part: candidates[0].content.parts[0].text
            JsonNode textNode = rootNode.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (textNode.isTextual()) {
                return textNode.asText();
            }

            logger.warn("Text node not found or not textual in Gemini response");
            return null;
        } catch (Exception e) {
            logger.error("Error extracting text from Gemini response: {}", e.getMessage());
            throw new IOException("Failed to parse Gemini response", e);
        }
    }

    /**
     * Removes markdown code block formatting from a response string.
     * Handles both ```json and ``` code block formats.
     *
     * @param response The response string that may contain markdown formatting.
     * @return The cleaned response string, or null if input is null.
     */
    public static String cleanMarkdownJson(String response) {
        if (response == null) {
            return null;
        }

        String cleaned = response.trim();

        // Remove markdown code block formatting
        if (cleaned.startsWith(JSON_CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(JSON_CODE_BLOCK_PREFIX.length()).trim();
        } else if (cleaned.startsWith(CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(CODE_BLOCK_PREFIX.length()).trim();
        }

        if (cleaned.endsWith(CODE_BLOCK_SUFFIX)) {
            cleaned = cleaned.substring(0, cleaned.length() - CODE_BLOCK_SUFFIX.length()).trim();
        }

        return cleaned;
    }

    /**
     * Attempts to parse a string as JSON and returns the parsed object.
     *
     * @param jsonString The JSON string to parse.
     * @param objectMapper The Jackson ObjectMapper instance.
     * @return The parsed JSON object, or null if parsing fails.
     */
    public static Object tryParseJson(String jsonString, ObjectMapper objectMapper) {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            return null;
        }

        try {
            return objectMapper.readValue(jsonString.trim(), Object.class);
        } catch (Exception e) {
            logger.debug("Failed to parse string as JSON: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Extracts JSON from a string that may contain JSON objects or arrays.
     * First tries to parse the entire string, then looks for JSON objects/arrays within the string.
     *
     * @param response The response string that may contain JSON.
     * @param objectMapper The Jackson ObjectMapper instance.
     * @return The extracted JSON object/array, or the original string if no valid JSON found.
     */
    public static Object extractJsonFromResponse(String response, ObjectMapper objectMapper) {
        if (response == null || response.trim().isEmpty()) {
            return "Empty response";
        }

        String cleanedResponse = cleanMarkdownJson(response);

        // Try to parse the entire cleaned response as JSON
        Object jsonObject = tryParseJson(cleanedResponse, objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully parsed entire response as JSON");
            return jsonObject;
        }

        // Try to find JSON array in the response
        jsonObject = extractJsonByDelimiters(cleanedResponse, '[', ']', objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully extracted JSON array from response");
            return jsonObject;
        }

        // Try to find JSON object in the response
        jsonObject = extractJsonByDelimiters(cleanedResponse, '{', '}', objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully extracted JSON object from response");
            return jsonObject;
        }

        // If all JSON parsing fails, return as text
        logger.debug("No valid JSON found, returning as plain text");
        return cleanedResponse;
    }

    private static Object extractJsonByDelimiters(String response, char startChar, char endChar, ObjectMapper objectMapper) {
        int startIndex = response.indexOf(startChar);
        int endIndex = response.lastIndexOf(endChar);

        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            String jsonSubstring = response.substring(startIndex, endIndex + 1);
            return tryParseJson(jsonSubstring, objectMapper);
        }

        return null;
    }
}
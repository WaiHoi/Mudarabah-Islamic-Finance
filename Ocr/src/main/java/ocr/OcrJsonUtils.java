package ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Utility class for JSON processing operations related to OCR responses.
 * Provides methods for parsing and extracting content from API responses.
 */
public class OcrJsonUtils {

    private static final Logger logger = LoggerFactory.getLogger(OcrJsonUtils.class);
    private static final String JSON_CODE_BLOCK_PREFIX = "```json";
    private static final String CODE_BLOCK_PREFIX = "```";

    /**
     * Extracts the primary text content from a Gemini AI API JSON response.
     * Navigates through the response structure to find the generated text content.
     *
     * @param jsonResponse Raw JSON response string from Gemini API.
     * @param objectMapper Jackson ObjectMapper instance for JSON parsing.
     * @return The extracted text content, or null if extraction fails.
     * @throws IOException If there's an error parsing the JSON response.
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
     * Handles both generic code blocks (```) and JSON-specific code blocks (```json).
     *
     * @param response The response string that may contain markdown formatting.
     * @return The cleaned response string without markdown code block markers, or null if input is null.
     */
    public static String cleanMarkdownJson(String response) {
        if (response == null) {
            return null;
        }

        String cleaned = response.trim();

        // Remove opening markdown code block formatting
        if (cleaned.startsWith(JSON_CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(JSON_CODE_BLOCK_PREFIX.length()).trim();
        } else if (cleaned.startsWith(CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(CODE_BLOCK_PREFIX.length()).trim();
        }

        // Remove closing markdown code block formatting
        if (cleaned.endsWith(CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(0, cleaned.length() - CODE_BLOCK_PREFIX.length()).trim();
        }

        return cleaned;
    }

    /**
     * Extracts JSON content from a string that may contain JSON objects or arrays.
     * Attempts multiple parsing strategies to handle various response formats.
     *
     * @param response The response string that may contain JSON content.
     * @param objectMapper Jackson ObjectMapper instance for JSON parsing.
     * @return Parsed JSON object/array, or the original cleaned text if no valid JSON is found.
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

    /**
     * Attempts to parse a string as JSON.
     *
     * @param jsonString The string to parse as JSON.
     * @param objectMapper Jackson ObjectMapper instance for parsing.
     * @return Parsed JSON object, or null if parsing fails.
     */
    private static Object tryParseJson(String jsonString, ObjectMapper objectMapper) {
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
     * Extracts JSON content between specified delimiters.
     *
     * @param response The response string to search.
     * @param startChar Opening delimiter character (e.g., '{' or '[').
     * @param endChar Closing delimiter character (e.g., '}' or ']').
     * @param objectMapper Jackson ObjectMapper instance for parsing.
     * @return Parsed JSON object if found and valid, null otherwise.
     */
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
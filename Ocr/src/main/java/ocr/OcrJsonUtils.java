package ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

// Utility class for JSON processing operations related to OCR responses
public class OcrJsonUtils {

    private static final Logger logger = LoggerFactory.getLogger(OcrJsonUtils.class);
    private static final String JSON_CODE_BLOCK_PREFIX = "```json";
    private static final String CODE_BLOCK_PREFIX = "```";

    // Extract text content from Gemini AI JSON response
    public static String extractTextFromGeminiResponse(String jsonResponse, ObjectMapper objectMapper) throws IOException {
        if (jsonResponse == null || jsonResponse.trim().isEmpty()) {
            logger.warn("JSON response is null or empty");
            return null;
        }

        try {
            JsonNode rootNode = objectMapper.readTree(jsonResponse);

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

    // Remove markdown code block formatting from response string
    public static String cleanMarkdownJson(String response) {
        if (response == null) {
            return null;
        }

        String cleaned = response.trim();

        if (cleaned.startsWith(JSON_CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(JSON_CODE_BLOCK_PREFIX.length()).trim();
        } else if (cleaned.startsWith(CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(CODE_BLOCK_PREFIX.length()).trim();
        }

        if (cleaned.endsWith(CODE_BLOCK_PREFIX)) {
            cleaned = cleaned.substring(0, cleaned.length() - CODE_BLOCK_PREFIX.length()).trim();
        }

        return cleaned;
    }

    // Extract JSON content from string with various parsing strategies
    public static Object extractJsonFromResponse(String response, ObjectMapper objectMapper) {
        if (response == null || response.trim().isEmpty()) {
            return "Empty response";
        }

        String cleanedResponse = cleanMarkdownJson(response);

        Object jsonObject = tryParseJson(cleanedResponse, objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully parsed entire response as JSON");
            return jsonObject;
        }

        jsonObject = extractJsonByDelimiters(cleanedResponse, '[', ']', objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully extracted JSON array from response");
            return jsonObject;
        }

        jsonObject = extractJsonByDelimiters(cleanedResponse, '{', '}', objectMapper);
        if (jsonObject != null) {
            logger.debug("Successfully extracted JSON object from response");
            return jsonObject;
        }

        logger.debug("No valid JSON found, returning as plain text");
        return cleanedResponse;
    }

    // Attempt to parse string as JSON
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

    // Extract JSON content between specified delimiters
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
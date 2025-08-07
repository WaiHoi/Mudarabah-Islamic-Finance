package ocr;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

/**
 * Service client for integrating with Google's Gemini AI API.
 * Handles OCR and text extraction from images using Gemini's vision capabilities.
 */
@Service
public class OcrGeminiAiClient {

    private static final Logger logger = LoggerFactory.getLogger(OcrGeminiAiClient.class);
    private static final String DEFAULT_IMAGE_MIME_TYPE = "image/png";
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(2);

    private final OcrApiConfig config;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /**
     * Constructs a new OcrGeminiAiClient with the specified configuration.
     *
     * @param config Configuration containing API keys and settings.
     */
    public OcrGeminiAiClient(OcrApiConfig config) {
        this.config = config;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * Calls Gemini API with text prompt and optional images for OCR processing.
     *
     * @param promptText The text prompt to send to Gemini AI.
     * @param imageBytesList List of image byte arrays to process. Can be null for text-only requests.
     * @param fileContentType MIME type of the images. Used to determine proper encoding.
     * @return The text response from Gemini AI, or null if the request fails.
     */
    public String callGeminiApi(String promptText, List<byte[]> imageBytesList, String fileContentType) {
        if (!config.hasValidGeminiApiKey()) {
            logger.error("Gemini API key is not configured. Please set gemini.api.key in your application.properties");
            return null;
        }

        try {
            HttpRequest request = buildHttpRequest(promptText, imageBytesList, fileContentType);
            logger.debug("Sending request to Gemini API...");

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return handleResponse(response);

        } catch (Exception e) {
            logger.error("Error calling Gemini API: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Calls Gemini API with text prompt only (no images).
     *
     * @param prompt The text prompt to send to Gemini AI.
     * @return The text response from Gemini AI, or null if the request fails.
     */
    public String callGeminiApi(String prompt) {
        return callGeminiApi(prompt, null, null);
    }

    /**
     * Builds the HTTP request for the Gemini API call.
     *
     * @param promptText The text prompt to include in the request.
     * @param imageBytesList List of image byte arrays to include.
     * @param fileContentType MIME type of the images.
     * @return Configured HttpRequest ready to be sent.
     * @throws IOException If there's an error building the request body.
     */
    private HttpRequest buildHttpRequest(String promptText, List<byte[]> imageBytesList, String fileContentType) throws IOException {
        String urlString = OcrApiConfig.GEMINI_API_BASE_URL + "/models/gemini-1.5-pro:generateContent?key=" + config.getGeminiApiKey();
        String requestBody = buildRequestBody(promptText, imageBytesList, fileContentType);

        return HttpRequest.newBuilder()
                .uri(URI.create(urlString))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();
    }

    /**
     * Builds the JSON request body for the Gemini API call.
     *
     * @param promptText The text prompt to include.
     * @param imageBytesList List of image byte arrays to include.
     * @param fileContentType MIME type of the images.
     * @return JSON string representing the request body.
     * @throws IOException If there's an error creating the JSON.
     */
    private String buildRequestBody(String promptText, List<byte[]> imageBytesList, String fileContentType) throws IOException {
        ObjectNode rootNode = objectMapper.createObjectNode();
        ArrayNode contentsArray = rootNode.putArray("contents");
        ObjectNode contentNode = contentsArray.addObject();
        ArrayNode partsArray = contentNode.putArray("parts");

        // Add text prompt part
        partsArray.addObject().put("text", promptText);

        // Add image parts if provided
        if (imageBytesList != null && !imageBytesList.isEmpty()) {
            String imageMimeType = determineImageMimeType(fileContentType);

            for (byte[] imageBytes : imageBytesList) {
                ObjectNode inlineDataNode = objectMapper.createObjectNode();
                inlineDataNode.put("mimeType", imageMimeType);
                inlineDataNode.put("data", Base64.getEncoder().encodeToString(imageBytes));
                partsArray.addObject().set("inlineData", inlineDataNode);
            }
        }

        return objectMapper.writeValueAsString(rootNode);
    }

    /**
     * Handles the HTTP response from the Gemini API.
     *
     * @param response The HTTP response received from the API.
     * @return Extracted text content from the response, or error message if the request failed.
     */
    private String handleResponse(HttpResponse<String> response) {
        int statusCode = response.statusCode();

        if (statusCode == 200) {
            String responseBody = response.body();
            logger.debug("Gemini API Success Response received");

            try {
                return OcrJsonUtils.extractTextFromGeminiResponse(responseBody, objectMapper);
            } catch (IOException e) {
                logger.error("Error extracting text from Gemini response: {}", e.getMessage());
                return null;
            }
        } else {
            String errorResponse = response.body();
            logger.error("Gemini API Error ({}): {}", statusCode, errorResponse);
            return "API Error " + statusCode + ": " + errorResponse;
        }
    }

    /**
     * Determines the appropriate MIME type for images based on the file content type.
     *
     * @param fileContentType The original file content type.
     * @return The MIME type to use for the image, defaulting to PNG if not an image type.
     */
    private String determineImageMimeType(String fileContentType) {
        if (fileContentType != null && fileContentType.startsWith("image/")) {
            return fileContentType;
        }
        return DEFAULT_IMAGE_MIME_TYPE;
    }
}
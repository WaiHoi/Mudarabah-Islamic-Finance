package net.lab.service;

import net.lab.config.ApiConfig;
import net.lab.util.JsonUtils;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@Service
public class GeminiAiClient {

    private static final Logger logger = LoggerFactory.getLogger(GeminiAiClient.class);
    private static final String DEFAULT_IMAGE_MIME_TYPE = "image/png";
    private static final int LOG_PREVIEW_LENGTH = 100;
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(2);
    private static final Duration CONNECTION_TIMEOUT = Duration.ofSeconds(30);

    private final ApiConfig config;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final Executor asyncExecutor;

    public GeminiAiClient(ApiConfig config) {
        this.config = config;
        this.objectMapper = new ObjectMapper();
        this.asyncExecutor = Executors.newFixedThreadPool(10);

        // Create HTTP client with connection pooling and timeouts
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECTION_TIMEOUT)
                .executor(asyncExecutor)
                .build();
    }

    /**
     * Calls Gemini API asynchronously with text prompt and optional images
     */
    public String callGeminiApiAsync(String promptText, List<byte[]> imageBytesList, String fileContentType) {
        if (!config.hasValidGeminiApiKey()) {
            logger.error("Gemini API key is not configured. Please set gemini.api.key in your application.properties");
            return null;
        }

        try {
            CompletableFuture<String> future = callGeminiApiAsyncInternal(promptText, imageBytesList, fileContentType);
            return future.join(); // Wait for completion
        } catch (Exception e) {
            logger.error("Error in async Gemini API call: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Internal async method that returns CompletableFuture
     */
    public CompletableFuture<String> callGeminiApiAsyncInternal(String promptText, List<byte[]> imageBytesList, String fileContentType) {
        if (!config.hasValidGeminiApiKey()) {
            logger.error("Gemini API key is not configured");
            return CompletableFuture.completedFuture(null);
        }

        try {
            HttpRequest request = buildHttpRequest(promptText, imageBytesList, fileContentType);

            logger.debug("Sending async request to Gemini with prompt: {}",
                    promptText.substring(0, Math.min(LOG_PREVIEW_LENGTH, promptText.length())) + "...");

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenCompose(this::handleAsyncResponse)
                    .exceptionally(throwable -> {
                        logger.error("Async Gemini API call failed: {}", throwable.getMessage(), throwable);
                        return null;
                    });

        } catch (Exception e) {
            logger.error("Error building async Gemini API request: {}", e.getMessage(), e);
            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * Legacy synchronous method for backward compatibility
     */
    public String callGeminiApi(String promptText, List<byte[]> imageBytesList, String fileContentType) {
        return callGeminiApiAsync(promptText, imageBytesList, fileContentType);
    }

    /**
     * Overloaded method for text-only requests
     */
    public String callGeminiApi(String prompt) {
        return callGeminiApiAsync(prompt, null, null);
    }

    /**
     * Batch processing - send multiple prompts in parallel
     */
    public CompletableFuture<List<String>> callGeminiApiBatch(List<GeminiRequest> requests) {
        List<CompletableFuture<String>> futures = requests.stream()
                .map(request -> callGeminiApiAsyncInternal(request.prompt, request.images, request.contentType))
                .toList();

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .toList());
    }

    private HttpRequest buildHttpRequest(String promptText, List<byte[]> imageBytesList, String fileContentType) throws IOException {
        String urlString = ApiConfig.GEMINI_API_BASE_URL + "/models/gemini-1.5-flash:generateContent?key=" + config.getGeminiApiKey();
        String requestBody = buildRequestBody(promptText, imageBytesList, fileContentType);

        return HttpRequest.newBuilder()
                .uri(URI.create(urlString))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();
    }

    private String buildRequestBody(String promptText, List<byte[]> imageBytesList, String fileContentType) throws IOException {
        ObjectNode rootNode = objectMapper.createObjectNode();
        ArrayNode contentsArray = rootNode.putArray("contents");
        ObjectNode contentNode = contentsArray.addObject();
        ArrayNode partsArray = contentNode.putArray("parts");

        // Add prompt text part
        partsArray.addObject().put("text", promptText);

        // Add image parts if provided
        addImageParts(partsArray, imageBytesList, fileContentType);

        return objectMapper.writeValueAsString(rootNode);
    }

    private void addImageParts(ArrayNode partsArray, List<byte[]> imageBytesList, String fileContentType) {
        if (imageBytesList != null && !imageBytesList.isEmpty()) {
            String imageMimeType = determineImageMimeType(fileContentType);

            for (byte[] imageBytes : imageBytesList) {
                ObjectNode inlineDataNode = objectMapper.createObjectNode();
                inlineDataNode.put("mimeType", imageMimeType);
                inlineDataNode.put("data", Base64.getEncoder().encodeToString(imageBytes));
                partsArray.addObject().set("inlineData", inlineDataNode);
            }
        }
    }

    private CompletableFuture<String> handleAsyncResponse(HttpResponse<String> response) {
        int statusCode = response.statusCode();

        if (statusCode == 200) {
            String responseBody = response.body();
            logger.debug("Gemini API Success Response received (async)");

            try {
                String extractedText = JsonUtils.extractTextFromGeminiResponse(responseBody, objectMapper);

                // Special handling for bank statements
                if (extractedText != null && isBankStatementResponse(extractedText)) {
                    logger.debug("Processing bank statement response (async)");
                    return CompletableFuture.completedFuture(validateBankStatementResponse(extractedText));
                }

                return CompletableFuture.completedFuture(extractedText);
            } catch (IOException e) {
                logger.error("Error extracting text from async Gemini response: {}", e.getMessage());
                return CompletableFuture.completedFuture(null);
            }
        } else {
            String errorResponse = response.body();
            logger.error("Gemini API Error (async) ({}): {}", statusCode, errorResponse);
            return CompletableFuture.completedFuture(null);
        }
    }

    private boolean isBankStatementResponse(String responseText) {
        return responseText.toLowerCase().contains("transactions") ||
                responseText.toLowerCase().contains("financial") ||
                responseText.toLowerCase().contains("bank statement");
    }

    private String determineImageMimeType(String fileContentType) {
        if (fileContentType != null && fileContentType.startsWith("image/")) {
            return fileContentType;
        }
        return DEFAULT_IMAGE_MIME_TYPE; // Default for PDF conversions and unknown types
    }

    private String validateBankStatementResponse(String response) {
        if (response == null || response.trim().isEmpty()) {
            logger.warn("Bank statement validation: Response is null or empty");
            return null;
        }

        String trimmedResponse = response.trim();
        logger.debug("Bank statement validation: Raw response length: {}", trimmedResponse.length());

        // Remove markdown formatting if present
        String cleanedResponse = JsonUtils.cleanMarkdownJson(trimmedResponse);

        // Check if response contains transaction array pattern
        boolean hasJsonStructure = cleanedResponse.contains("[") && cleanedResponse.contains("]");
        boolean hasDateField = cleanedResponse.contains("\"date\"") || cleanedResponse.contains("'date'");
        boolean hasTransactionType = cleanedResponse.contains("\"transactionType\"") || cleanedResponse.contains("'transactionType'");

        logger.debug("Bank statement validation: hasJsonStructure={}, hasDateField={}, hasTransactionType={}",
                hasJsonStructure, hasDateField, hasTransactionType);

        if (hasJsonStructure && (hasDateField || hasTransactionType)) {
            logger.debug("Bank statement validation: Accepted response");
            return cleanedResponse;
        }

        // If not properly formatted, log and return the response anyway for debugging
        logger.warn("Bank statement validation: Response doesn't match expected format, returning as-is for debugging");
        return cleanedResponse;
    }

    /**
     * Helper class for batch requests
     */
    public static class GeminiRequest {
        public final String prompt;
        public final List<byte[]> images;
        public final String contentType;

        public GeminiRequest(String prompt, List<byte[]> images, String contentType) {
            this.prompt = prompt;
            this.images = images;
            this.contentType = contentType;
        }

        public GeminiRequest(String prompt) {
            this(prompt, null, null);
        }
    }

    /**
     * Graceful shutdown of the async executor
     */
    public void shutdown() {
        if (asyncExecutor instanceof java.util.concurrent.ExecutorService) {
            ((java.util.concurrent.ExecutorService) asyncExecutor).shutdown();
        }
    }
}
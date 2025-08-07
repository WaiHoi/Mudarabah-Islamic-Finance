package geminianalysis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Service class for analyzing data using Google's Gemini AI API.
 *
 * <p>This class provides a high-level interface for communicating with the Gemini AI API
 * to perform data analysis operations. It handles HTTP communication, request formatting,
 * response parsing, and error handling.</p>
 *
 * <p><strong>Key features:</strong></p>
 * <ul>
 *   <li>Secure API key management</li>
 *   <li>Configurable HTTP timeouts for reliable communication</li>
 *   <li>Automatic JSON parsing of structured responses</li>
 *   <li>Fallback to raw text for non-JSON responses</li>
 *   <li>Comprehensive error handling and logging</li>
 *   <li>Resource cleanup support</li>
 * </ul>
 *
 * <p><strong>Usage example:</strong></p>
 * <pre>{@code
 * GeminiAnalyzer analyzer = new GeminiAnalyzer("your-api-key");
 * try {
 *     GeminiResponse response = analyzer.analyzeData("Sample data to analyze");
 *     if (response.isSuccess()) {
 *         System.out.println("Analysis: " + response.getSummary());
 *     }
 * } finally {
 *     analyzer.close(); // Important: cleanup resources
 * }
 * }</pre>
 *
 * <p><strong>Thread Safety:</strong> This class is thread-safe and can be used
 * concurrently from multiple threads. The underlying OkHttp client handles
 * connection pooling and concurrent requests efficiently.</p>
 *
 * @author Your Name
 * @version 1.0
 * @since 1.0
 */
public class GeminiAnalyzer {

    private static final Logger logger = LoggerFactory.getLogger(GeminiAnalyzer.class);

    /** The base URL for Gemini API generateContent endpoint */
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-pro:generateContent";

    /** MediaType constant for JSON requests */
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    /** HTTP client for API communication */
    private final OkHttpClient client;

    /** JSON object mapper for request/response handling */
    private final ObjectMapper objectMapper;

    /** Gemini API key for authentication */
    private final String apiKey;

    /**
     * Constructs a new GeminiAnalyzer with the specified API key.
     *
     * <p>This constructor initializes the HTTP client with appropriate timeouts
     * and creates the JSON object mapper. The API key is validated to ensure
     * it's not null or empty.</p>
     *
     * <p><strong>Note:</strong> Remember to call {@link #close()} when done to
     * properly cleanup HTTP client resources.</p>
     *
     * @param apiKey the Gemini API key for authentication (required)
     * @throws IllegalArgumentException if apiKey is null or empty
     */
    public GeminiAnalyzer(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }

        this.apiKey = apiKey;
        this.objectMapper = new ObjectMapper();
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Analyzes the provided data using Gemini AI with a custom prompt.
     *
     * <p>This method sends the data to Gemini AI for analysis, optionally using
     * a custom prompt to guide the analysis. The AI will attempt to return
     * structured JSON analysis when possible.</p>
     *
     * <p>The method handles the complete request/response cycle including:</p>
     * <ul>
     *   <li>Building the analysis prompt</li>
     *   <li>Formatting the API request</li>
     *   <li>Making the HTTP call</li>
     *   <li>Parsing the response</li>
     *   <li>Extracting and parsing JSON analysis</li>
     * </ul>
     *
     * @param data the data to analyze (required)
     * @param analysisPrompt optional custom prompt to guide the AI analysis.
     *                      If null, a default analysis prompt will be used
     * @return GeminiResponse containing the analysis results or error information
     * @throws IOException if the HTTP request fails or network communication issues occur
     *
     * @see #analyzeData(String)
     * @see GeminiResponse
     */
    public GeminiResponse analyzeData(String data, String analysisPrompt) throws IOException {
        String prompt = buildAnalysisPrompt(data, analysisPrompt);
        String requestBody = buildRequestBody(prompt);

        Request request = new Request.Builder()
                .url(GEMINI_API_URL + "?key=" + apiKey)
                .post(RequestBody.create(requestBody, JSON))
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                logger.error("Gemini API request failed with code: {}", response.code());
                throw new IOException("Unexpected response code: " + response.code());
            }

            String responseBody = response.body().string();
            return parseGeminiResponse(responseBody);
        }
    }

    /**
     * Analyzes data using Gemini AI with default prompting.
     *
     * <p>This is a convenience method that uses a default analysis prompt
     * asking for JSON-formatted insights. It's equivalent to calling
     * {@code analyzeData(data, "Analyze this data and provide insights in JSON format")}.</p>
     *
     * @param data the data to analyze (required)
     * @return GeminiResponse containing the analysis results or error information
     * @throws IOException if the HTTP request fails or network communication issues occur
     *
     * @see #analyzeData(String, String)
     */
    public GeminiResponse analyzeData(String data) throws IOException {
        return analyzeData(data, "Analyze this data and provide insights in JSON format");
    }

    /**
     * Builds the complete analysis prompt for Gemini AI.
     *
     * <p>This method constructs a comprehensive prompt that includes the user's
     * custom prompt (if provided) and specific instructions for JSON formatting.
     * The prompt guides the AI to return structured analysis with specific fields.</p>
     *
     * @param data the data to be analyzed
     * @param analysisPrompt optional custom prompt from the user
     * @return the complete formatted prompt for the AI
     */
    private String buildAnalysisPrompt(String data, String analysisPrompt) {
        String basePrompt = analysisPrompt != null ? analysisPrompt :
                "Analyze the following data and provide insights";

        return String.format("""
            %s. Please respond with a JSON object containing your analysis.
            
            Data to analyze:
            %s
            
            Respond only with valid JSON in the following structure:
            {
                "summary": "Brief summary of the data",
                "insights": ["insight 1", "insight 2", "..."],
                "metrics": {
                    "key_metric_1": "value",
                    "key_metric_2": "value"
                },
                "recommendations": ["recommendation 1", "recommendation 2"],
                "confidence": "high/medium/low"
            }
            """, basePrompt, data);
    }

    /**
     * Builds the JSON request body for the Gemini API.
     *
     * <p>This method constructs a properly formatted JSON request using string
     * formatting. The request includes the analysis prompt and generation
     * configuration parameters for controlling the AI's response behavior.</p>
     *
     * @param prompt the analysis prompt to include in the request
     * @return the JSON request body as a string
     * @throws IOException if JSON formatting fails
     */
    private String buildRequestBody(String prompt) throws IOException {
        String requestJson = String.format("""
            {
                "contents": [{
                    "parts": [{
                        "text": "%s"
                    }]
                }],
                "generationConfig": {
                    "temperature": 0.3,
                    "topK": 40,
                    "topP": 0.95,
                    "maxOutputTokens": 1024
                }
            }
            """, prompt.replace("\"", "\\\"").replace("\n", "\\n"));

        return requestJson;
    }

    /**
     * Parses the response from Gemini API into a GeminiResponse object.
     *
     * <p>This method extracts the text content from the Gemini API response
     * structure and attempts to parse it as JSON. If JSON parsing succeeds,
     * both raw text and structured JSON are included in the response.</p>
     *
     * <p>The method handles the nested structure of Gemini responses:
     * candidates -> content -> parts -> text</p>
     *
     * @param responseBody the raw JSON response from Gemini API
     * @return GeminiResponse object containing parsed results or error information
     * @throws IOException if JSON parsing of the API response fails
     */
    private GeminiResponse parseGeminiResponse(String responseBody) throws IOException {
        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode candidatesNode = rootNode.path("candidates");

            if (candidatesNode.isArray() && candidatesNode.size() > 0) {
                JsonNode firstCandidate = candidatesNode.get(0);
                JsonNode contentNode = firstCandidate.path("content");
                JsonNode partsNode = contentNode.path("parts");

                if (partsNode.isArray() && partsNode.size() > 0) {
                    String text = partsNode.get(0).path("text").asText();

                    // Try to parse the analysis as JSON
                    JsonNode analysisJson = parseAnalysisJson(text);

                    return new GeminiResponse(
                            true,
                            text,
                            analysisJson,
                            null
                    );
                }
            }

            return new GeminiResponse(false, null, null, "No valid response from Gemini");

        } catch (Exception e) {
            logger.error("Error parsing Gemini response", e);
            return new GeminiResponse(false, null, null, "Failed to parse response: " + e.getMessage());
        }
    }

    /**
     * Attempts to parse the AI response text as JSON analysis.
     *
     * <p>This method tries to extract and parse JSON content from the AI response.
     * It handles common scenarios where the JSON might be wrapped in markdown
     * code blocks or mixed with other text.</p>
     *
     * <p>Parsing strategies:</p>
     * <ol>
     *   <li>Look for ```json code blocks and extract content</li>
     *   <li>Check if the entire response is valid JSON</li>
     *   <li>Return null if no valid JSON is found</li>
     * </ol>
     *
     * @param text the raw text response from Gemini AI
     * @return JsonNode containing the parsed analysis, or null if parsing fails
     */
    private JsonNode parseAnalysisJson(String text) {
        try {
            // Try to extract JSON from the response text
            String jsonText = text.trim();

            // Look for JSON block markers and extract
            if (jsonText.contains("```json")) {
                int start = jsonText.indexOf("```json") + 7;
                int end = jsonText.indexOf("```", start);
                if (end > start) {
                    jsonText = jsonText.substring(start, end).trim();
                }
            }

            // If it starts and ends with braces, try to parse as JSON
            if (jsonText.startsWith("{") && jsonText.endsWith("}")) {
                return objectMapper.readTree(jsonText);
            }

            return null;
        } catch (Exception e) {
            logger.warn("Could not parse analysis as JSON: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Closes the analyzer and cleans up HTTP client resources.
     *
     * <p>This method shuts down the HTTP client's thread pools and clears
     * connection pools to prevent resource leaks. It should be called when
     * the analyzer is no longer needed, typically in a finally block or
     * using try-with-resources pattern.</p>
     *
     * <p><strong>Note:</strong> After calling this method, the analyzer
     * should not be used for further analysis operations.</p>
     */
    public void close() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
    }
}
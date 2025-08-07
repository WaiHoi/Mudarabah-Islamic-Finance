package geminianalysis;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for Gemini AI data analysis operations.
 *
 * <p>This controller provides endpoints for analyzing various types of data using Google's Gemini AI.
 * It supports both structured JSON analysis and raw text analysis depending on the AI's response format.
 * The controller handles proper initialization of the Gemini analyzer, error handling, and response formatting.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Data analysis with customizable prompts</li>
 *   <li>Health check endpoint for service monitoring</li>
 *   <li>Automatic API key configuration from properties or environment variables</li>
 *   <li>Comprehensive error handling and logging</li>
 * </ul>
 *
 * @author Your Name
 * @version 1.0
 * @since 1.0
 */
@RestController
@RequestMapping("/gemini")
public class GeminiController {

    private static final Logger logger = LoggerFactory.getLogger(GeminiController.class);

    /**
     * Gemini API key configured via application properties or environment variable.
     * Falls back to GEMINI_API_KEY environment variable if not set in properties.
     */
    @Value("${gemini.api.key:#{environment.GEMINI_API_KEY}}")
    private String apiKey;

    /** The main service component for Gemini API communication */
    private GeminiAnalyzer geminiAnalyzer;

    /** JSON object mapper for response serialization */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Initializes the Gemini analyzer after bean construction.
     *
     * <p>This method validates the API key configuration and creates the GeminiAnalyzer instance.
     * If the API key is not properly configured, it throws an IllegalStateException to prevent
     * the application from starting with invalid configuration.</p>
     *
     * @throws IllegalStateException if the API key is null, empty, or not configured
     */
    @PostConstruct
    public void init() {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            logger.error("Gemini API key not configured. Set gemini.api.key property or GEMINI_API_KEY environment variable");
            throw new IllegalStateException("Gemini API key is required");
        }
        this.geminiAnalyzer = new GeminiAnalyzer(apiKey);
        logger.info("GeminiController initialized successfully");
    }

    /**
     * Cleans up resources before bean destruction.
     *
     * <p>This method ensures proper cleanup of the HTTP client and other resources
     * used by the GeminiAnalyzer to prevent resource leaks.</p>
     */
    @PreDestroy
    public void cleanup() {
        if (geminiAnalyzer != null) {
            geminiAnalyzer.close();
            logger.info("GeminiAnalyzer closed");
        }
    }

    /**
     * Analyzes the provided data using Gemini AI.
     *
     * <p>This endpoint accepts data for analysis along with an optional custom prompt.
     * The AI will attempt to provide structured JSON analysis when possible, falling back
     * to raw text responses when structured analysis isn't available.</p>
     *
     * <p>Response format varies based on AI output:</p>
     * <ul>
     *   <li><strong>Structured:</strong> JSON analysis with summary, insights, metrics, and recommendations</li>
     *   <li><strong>Text:</strong> Raw text analysis when JSON parsing fails</li>
     * </ul>
     *
     * @param request the analysis request containing data and optional prompt
     * @return ResponseEntity containing analysis results or error information
     *
     * @apiNote
     * <strong>Request format:</strong>
     * <pre>{@code
     * {
     *   "data": "Your data to analyze (required)",
     *   "prompt": "Custom analysis prompt (optional)"
     * }
     * }</pre>
     *
     * <strong>Success response format:</strong>
     * <pre>{@code
     * {
     *   "success": true,
     *   "timestamp": 1642778400000,
     *   "analysisType": "structured|text",
     *   "analysis": {...}, // JSON object or string
     *   "summary": "Brief summary",
     *   "confidence": "high|medium|low"
     * }
     * }</pre>
     *
     * <strong>Error response format:</strong>
     * <pre>{@code
     * {
     *   "success": false,
     *   "error": "Error description"
     * }
     * }</pre>
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeData(@RequestBody AnalysisRequest request) {
        logger.info("Received analysis request for data type: {}",
                request.getData() != null ? "provided" : "missing");

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate request
            if (request.getData() == null || request.getData().trim().isEmpty()) {
                response.put("success", false);
                response.put("error", "Data field is required and cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }

            // Perform analysis
            GeminiResponse geminiResponse = geminiAnalyzer.analyzeData(
                    request.getData(),
                    request.getPrompt()
            );

            if (geminiResponse.isSuccess()) {
                response.put("success", true);
                response.put("timestamp", System.currentTimeMillis());

                if (geminiResponse.hasJsonAnalysis()) {
                    // Return structured JSON analysis
                    response.put("analysisType", "structured");
                    response.put("analysis", geminiResponse.getAnalysisJson());
                    response.put("summary", geminiResponse.getSummary());
                    response.put("confidence", geminiResponse.getConfidence());
                } else {
                    // Return raw text analysis
                    response.put("analysisType", "text");
                    response.put("analysis", geminiResponse.getRawResponse());
                }

                logger.info("Analysis completed successfully");
                return ResponseEntity.ok(response);

            } else {
                response.put("success", false);
                response.put("error", geminiResponse.getErrorMessage());
                logger.warn("Analysis failed: {}", geminiResponse.getErrorMessage());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }

        } catch (IOException e) {
            response.put("success", false);
            response.put("error", "Failed to communicate with Gemini API: " + e.getMessage());
            logger.error("IOException during analysis", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Unexpected error occurred during analysis");
            logger.error("Unexpected error during analysis", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Health check endpoint for monitoring service status.
     *
     * <p>This endpoint provides information about the service health, including
     * whether the API key is properly configured. It's useful for load balancers,
     * monitoring systems, and operational health checks.</p>
     *
     * @return ResponseEntity containing health status information
     *
     * @apiNote
     * <strong>Response format:</strong>
     * <pre>{@code
     * {
     *   "status": "UP",
     *   "service": "gemini-analysis",
     *   "timestamp": 1642778400000,
     *   "apiKeyConfigured": true
     * }
     * }</pre>
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "gemini-analysis");
        health.put("timestamp", System.currentTimeMillis());
        health.put("apiKeyConfigured", apiKey != null && !apiKey.trim().isEmpty());
        return ResponseEntity.ok(health);
    }

    /**
     * Data Transfer Object for analysis requests.
     *
     * <p>This class encapsulates the request parameters for data analysis operations.
     * It provides proper encapsulation of request data with getter and setter methods
     * for JSON serialization/deserialization.</p>
     *
     * @since 1.0
     */
    public static class AnalysisRequest {

        /** The data to be analyzed by Gemini AI */
        private String data;

        /** Optional custom prompt to guide the AI analysis */
        private String prompt;

        /**
         * Default constructor for JSON deserialization.
         */
        public AnalysisRequest() {}

        /**
         * Constructs an analysis request with data and prompt.
         *
         * @param data the data to analyze
         * @param prompt the analysis prompt (can be null)
         */
        public AnalysisRequest(String data, String prompt) {
            this.data = data;
            this.prompt = prompt;
        }

        /**
         * Gets the data to be analyzed.
         *
         * @return the data string, or null if not set
         */
        public String getData() {
            return data;
        }

        /**
         * Sets the data to be analyzed.
         *
         * @param data the data string to analyze
         */
        public void setData(String data) {
            this.data = data;
        }

        /**
         * Gets the analysis prompt.
         *
         * @return the prompt string, or null if not set
         */
        public String getPrompt() {
            return prompt;
        }

        /**
         * Sets the analysis prompt.
         *
         * @param prompt the prompt string to guide analysis
         */
        public void setPrompt(String prompt) {
            this.prompt = prompt;
        }
    }
}
package geminianalysis;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Immutable response wrapper for Gemini AI analysis results.
 *
 * <p>This class encapsulates the response from Gemini AI analysis operations, providing
 * a consistent interface for accessing both successful results and error information.
 * It supports both structured JSON analysis and raw text responses.</p>
 *
 * <p>The class follows an immutable design pattern where all fields are final and set
 * during construction. This ensures thread safety and prevents accidental modification
 * of response data.</p>
 *
 * <p><strong>Usage examples:</strong></p>
 * <pre>{@code
 * // Successful analysis with JSON structure
 * GeminiResponse response = analyzer.analyzeData("sample data");
 * if (response.isSuccess() && response.hasJsonAnalysis()) {
 *     String summary = response.getSummary();
 *     String confidence = response.getConfidence();
 * }
 *
 * // Handling errors
 * if (!response.isSuccess()) {
 *     logger.error("Analysis failed: {}", response.getErrorMessage());
 * }
 * }</pre>
 *
 * @author Your Name
 * @version 1.0
 * @since 1.0
 */
public class GeminiResponse {

    /** Indicates whether the analysis operation was successful */
    private final boolean success;

    /** Raw text response from Gemini AI (may contain JSON or plain text) */
    private final String rawResponse;

    /** Parsed JSON analysis structure (null if parsing failed or not JSON) */
    private final JsonNode analysisJson;

    /** Error message if the operation failed (null if successful) */
    private final String errorMessage;

    /**
     * Constructs a new GeminiResponse with the specified parameters.
     *
     * <p>This constructor is typically used by the GeminiAnalyzer class to create
     * response objects. For successful operations, errorMessage should be null.
     * For failed operations, rawResponse and analysisJson should be null.</p>
     *
     * @param success true if the analysis was successful, false otherwise
     * @param rawResponse the raw text response from Gemini AI (may be null for failures)
     * @param analysisJson the parsed JSON analysis (may be null if parsing failed or not applicable)
     * @param errorMessage the error message for failed operations (may be null for successes)
     */
    public GeminiResponse(boolean success, String rawResponse, JsonNode analysisJson, String errorMessage) {
        this.success = success;
        this.rawResponse = rawResponse;
        this.analysisJson = analysisJson;
        this.errorMessage = errorMessage;
    }

    /**
     * Indicates whether the analysis operation was successful.
     *
     * <p>A successful response means the Gemini API was contacted successfully and
     * returned a valid response. It doesn't guarantee that the response contains
     * structured JSON data - use {@link #hasJsonAnalysis()} to check for that.</p>
     *
     * @return true if the analysis was successful, false if an error occurred
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Returns the raw text response from Gemini AI.
     *
     * <p>This contains the complete, unprocessed response text from the AI.
     * For successful JSON analyses, this will contain the JSON structure as text.
     * For text-only responses, this contains the analysis content directly.</p>
     *
     * @return the raw response text, or null if the operation failed
     */
    public String getRawResponse() {
        return rawResponse;
    }

    /**
     * Returns the parsed JSON analysis structure.
     *
     * <p>This method returns a JsonNode representation of the structured analysis
     * if Gemini returned valid JSON. The typical structure includes fields like
     * 'summary', 'insights', 'metrics', 'recommendations', and 'confidence'.</p>
     *
     * <p>Use {@link #hasJsonAnalysis()} to check if JSON analysis is available
     * before calling this method.</p>
     *
     * @return the parsed JSON analysis, or null if parsing failed or not applicable
     * @see #hasJsonAnalysis()
     * @see #getJsonField(String)
     */
    public JsonNode getAnalysisJson() {
        return analysisJson;
    }

    /**
     * Returns the error message if the operation failed.
     *
     * <p>This provides detailed information about what went wrong during the
     * analysis operation. Common error scenarios include network failures,
     * API key issues, rate limiting, or malformed responses.</p>
     *
     * @return the error message for failed operations, or null if successful
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Convenience method to check if structured JSON analysis is available.
     *
     * <p>This method returns true if the Gemini AI response was successfully
     * parsed as JSON and contains structured analysis data. Use this method
     * before accessing JSON-specific fields or methods.</p>
     *
     * @return true if JSON analysis is available, false otherwise
     * @see #getAnalysisJson()
     * @see #getJsonField(String)
     */
    public boolean hasJsonAnalysis() {
        return analysisJson != null;
    }

    /**
     * Convenience method to extract a specific field from the JSON analysis.
     *
     * <p>This method safely extracts field values from the JSON structure,
     * handling both text and complex field types. If the field doesn't exist
     * or JSON analysis isn't available, it returns null.</p>
     *
     * <p><strong>Common field names:</strong></p>
     * <ul>
     *   <li><code>summary</code> - Brief analysis summary</li>
     *   <li><code>confidence</code> - Confidence level (high/medium/low)</li>
     *   <li><code>insights</code> - Array of key insights</li>
     *   <li><code>recommendations</code> - Array of recommendations</li>
     * </ul>
     *
     * @param fieldName the name of the field to extract
     * @return the field value as a string, or null if not found or not available
     * @see #hasJsonAnalysis()
     * @see #getSummary()
     * @see #getConfidence()
     */
    public String getJsonField(String fieldName) {
        if (analysisJson != null && analysisJson.has(fieldName)) {
            JsonNode field = analysisJson.get(fieldName);
            return field.isTextual() ? field.asText() : field.toString();
        }
        return null;
    }

    /**
     * Convenience method to get the analysis summary.
     *
     * <p>Extracts the 'summary' field from the JSON analysis, which typically
     * contains a brief overview of the key findings. This is equivalent to
     * calling {@code getJsonField("summary")}.</p>
     *
     * @return the analysis summary, or null if not available
     * @see #getJsonField(String)
     */
    public String getSummary() {
        return getJsonField("summary");
    }

    /**
     * Convenience method to get the confidence level.
     *
     * <p>Extracts the 'confidence' field from the JSON analysis, which typically
     * indicates how confident the AI is in its analysis (high/medium/low).
     * This is equivalent to calling {@code getJsonField("confidence")}.</p>
     *
     * @return the confidence level, or null if not available
     * @see #getJsonField(String)
     */
    public String getConfidence() {
        return getJsonField("confidence");
    }

    /**
     * Returns a string representation of this response.
     *
     * <p>For successful responses, indicates whether JSON analysis is available.
     * For failed responses, includes the error message for debugging purposes.</p>
     *
     * @return a string representation of the response status
     */
    @Override
    public String toString() {
        if (success) {
            return String.format("GeminiResponse{success=true, hasJson=%s}", hasJsonAnalysis());
        } else {
            return String.format("GeminiResponse{success=false, error='%s'}", errorMessage);
        }
    }
}
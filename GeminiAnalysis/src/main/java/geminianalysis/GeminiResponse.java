package geminianalysis;

import com.fasterxml.jackson.databind.JsonNode;

public class GeminiResponse {
    private final boolean success;
    private final String rawResponse;
    private final JsonNode analysisJson;
    private final String errorMessage;

    public GeminiResponse(boolean success, String rawResponse, JsonNode analysisJson, String errorMessage) {
        this.success = success;
        this.rawResponse = rawResponse;
        this.analysisJson = analysisJson;
        this.errorMessage = errorMessage;
    }

    /**
     * Returns true if the analysis was successful
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Returns the raw text response from Gemini
     */
    public String getRawResponse() {
        return rawResponse;
    }

    /**
     * Returns the parsed JSON analysis (null if parsing failed)
     */
    public JsonNode getAnalysisJson() {
        return analysisJson;
    }

    /**
     * Returns error message if the request failed
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Convenience method to check if JSON analysis is available
     */
    public boolean hasJsonAnalysis() {
        return analysisJson != null;
    }

    /**
     * Convenience method to get a specific field from the JSON analysis
     */
    public String getJsonField(String fieldName) {
        if (analysisJson != null && analysisJson.has(fieldName)) {
            JsonNode field = analysisJson.get(fieldName);
            return field.isTextual() ? field.asText() : field.toString();
        }
        return null;
    }

    /**
     * Convenience method to get the summary from analysis
     */
    public String getSummary() {
        return getJsonField("summary");
    }

    /**
     * Convenience method to get confidence level
     */
    public String getConfidence() {
        return getJsonField("confidence");
    }

    @Override
    public String toString() {
        if (success) {
            return String.format("GeminiResponse{success=true, hasJson=%s}", hasJsonAnalysis());
        } else {
            return String.format("GeminiResponse{success=false, error='%s'}", errorMessage);
        }
    }
}
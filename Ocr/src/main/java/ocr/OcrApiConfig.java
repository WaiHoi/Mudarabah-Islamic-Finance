package ocr;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Configuration component for OCR API settings.
 * Manages API keys and endpoints for external services like Gemini AI.
 */
@Component
public class OcrApiConfig {

    /** Base URL for the Gemini AI API */
    public static final String GEMINI_API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    /** Gemini API key loaded from application properties */
    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    /**
     * Gets the configured Gemini API key.
     *
     * @return The Gemini API key from configuration, or empty string if not set.
     */
    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    /**
     * Checks if a valid Gemini API key is configured.
     * A valid key is non-null and not empty after trimming whitespace.
     *
     * @return true if the API key is valid, false otherwise.
     */
    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }
}
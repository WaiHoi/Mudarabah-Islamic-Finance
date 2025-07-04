package net.lab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ApiConfig {

    // Base URL for Gemini API (no API key in URL)
    // For Vertex AI (enterprise), it would be region-specific:
    // e.g., "https://us-central1-aiplatform.googleapis.com/v1beta1/projects/YOUR_PROJECT_ID/locations/us-central1"
    // For the public Gemini API (without Vertex AI), it's simpler:
    public static final String GEMINI_API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    // This API key is NOT used for Gemini API authentication in this direct HTTP client setup.
    // It's kept here just in case you have other services that might use a simple API key.
    @Value("${gemini.api.key:}") // Default to empty string if not set
    private String geminiApiKey;

    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }
}
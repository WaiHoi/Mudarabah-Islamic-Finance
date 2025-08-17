package ocr;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Configuration component for OCR API settings
@Component
public class OcrApiConfig {

    public static final String GEMINI_API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    // Get configured Gemini API key
    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    // Check if valid Gemini API key is configured
    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }
}
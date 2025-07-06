package net.lab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ApiConfig {

    public static final String GEMINI_API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    public String getGeminiApiKey() {
        return geminiApiKey;
    }

    public boolean hasValidGeminiApiKey() {
        return geminiApiKey != null && !geminiApiKey.trim().isEmpty();
    }
}
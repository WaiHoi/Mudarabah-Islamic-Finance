package com.example.ocr.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcrResponse {
    private String documentType;
    // Changed from String to Object to support both JSON objects and plain text
    private Object geminiAnalysis;
    private String errorMessage;
}
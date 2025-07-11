package net.lab.controller;

import net.lab.service.OcrGeminiAiClient;
import net.lab.service.OcrService;
import net.lab.util.OcrJsonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ocr")
public class OcrController {

    private static final Logger logger = LoggerFactory.getLogger(OcrController.class);
    private static final int RESPONSE_PREVIEW_LENGTH = 200;
    private static final String DEFAULT_CONTENT_TYPE = "image/jpeg";

    @Autowired
    private OcrService ocrService;

    @Autowired
    private OcrGeminiAiClient geminiAiClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    // Prompts for different document types
    // Only change the DOCUMENT_PROMPTS in your OcrController.java:
    private static final Map<String, String> DOCUMENT_PROMPTS = Map.of(
            "ektp", "Extract all the text that is visible in this Indonesian identity card (e-KTP). Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "menu", "Extract all the text that is visible in this menu document. Transcribe exactly what you see, including all menu items, prices, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "plan", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, tables, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "bankstatement", "Extract all the text that is visible in this bank statement document. Transcribe exactly what you see, including all transactions, dates, amounts, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "general", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document."
    );

    // DTO for request body
    public static class ProcessRequest {
        private String ektp;
        private String menu;
        private String plan;
        private String bankstatement;
        private String general;

        // Default constructor
        public ProcessRequest() {}

        // Getters and setters
        public String getEktp() { return ektp; }
        public void setEktp(String ektp) { this.ektp = ektp; }

        public String getMenu() { return menu; }
        public void setMenu(String menu) { this.menu = menu; }

        public String getPlan() { return plan; }
        public void setPlan(String plan) { this.plan = plan; }

        public String getBankstatement() { return bankstatement; }
        public void setBankstatement(String bankstatement) { this.bankstatement = bankstatement; }

        public String getGeneral() { return general; }
        public void setGeneral(String general) { this.general = general; }
    }

    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processDocuments(@RequestBody ProcessRequest request) {
        try {
            Map<String, Object> response = new HashMap<>();
            Map<String, Object> results = new HashMap<>();
            ProcessingStats stats = new ProcessingStats();

            // Process documents from URLs
            processDocumentFromUrl(request.getEktp(), "ektp", results, stats);
            processDocumentFromUrl(request.getMenu(), "menu", results, stats);
            processDocumentFromUrl(request.getPlan(), "plan", results, stats);
            processDocumentFromUrl(request.getBankstatement(), "bankstatement", results, stats);
            processDocumentFromUrl(request.getGeneral(), "general", results, stats);

            if (stats.totalFiles == 0) {
                return createErrorResponse("No files provided for processing.", HttpStatus.BAD_REQUEST);
            }

            response.put("totalFiles", stats.totalFiles);
            response.put("processedFiles", stats.processedFiles);
            response.put("results", results);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Unexpected error processing documents: {}", e.getMessage(), e);
            return createErrorResponse("An unexpected error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OCR API is running");
    }

    /**
     * Universal method to process any document type from URL
     */
    private void processDocumentFromUrl(String documentUrl, String documentType, Map<String, Object> results, ProcessingStats stats) {
        if (documentUrl == null || documentUrl.trim().isEmpty()) {
            return;
        }

        // Get existing results for this document type or create new list
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> typeResults = (List<Map<String, Object>>) results.computeIfAbsent(documentType, k -> new ArrayList<>());

        String prompt = DOCUMENT_PROMPTS.get(documentType);
        if (prompt == null) {
            logger.error("No prompt defined for document type: {}", documentType);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("filename", documentType + "_from_url");
            errorResult.put("documentType", documentType);
            errorResult.put("error", "Unsupported document type: " + documentType);
            typeResults.add(errorResult);
            return;
        }

        try {
            stats.totalFiles++;
            logger.info("Processing {} document from URL: {}", documentType, documentUrl);

            // Download file from URL
            Map<String, Object> downloadResult = downloadFileFromUrl(documentUrl);
            byte[] fileData = (byte[]) downloadResult.get("data");
            String actualContentType = (String) downloadResult.get("contentType");

            // Process the file data directly
            Map<String, Object> fileResult = processFile(
                    documentType + "_from_url",
                    fileData,
                    documentType,
                    prompt,
                    actualContentType  // <-- Now using actual content type!
            );
            typeResults.add(fileResult);

            if (fileResult.containsKey("success")) {
                stats.processedFiles++;
            }

        } catch (Exception e) {
            logger.error("Error processing {} from URL {}: {}", documentType, documentUrl, e.getMessage(), e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("filename", documentType + "_from_url");
            errorResult.put("documentType", documentType);
            errorResult.put("error", "Failed to process " + documentType + " from URL: " + e.getMessage());
            typeResults.add(errorResult);
        }
    }

    /**
     * Download file from URL and detect content type
     */
    private Map<String, Object> downloadFileFromUrl(String fileUrl) {
        try {
            logger.info("Downloading file from URL: {}", fileUrl);

            // Decode URL first to prevent double encoding
            String decodedUrl = java.net.URLDecoder.decode(fileUrl, java.nio.charset.StandardCharsets.UTF_8);
            logger.info("Decoded URL: {}", decodedUrl);

            ResponseEntity<byte[]> response = restTemplate.getForEntity(decodedUrl, byte[].class);
            byte[] fileData = response.getBody();

            // Detect content type
            String contentType = DEFAULT_CONTENT_TYPE;
            if (response.getHeaders().getContentType() != null) {
                contentType = response.getHeaders().getContentType().toString();
            } else if (decodedUrl.toLowerCase().endsWith(".pdf")) {
                contentType = "application/pdf";
            }

            if (fileData == null || fileData.length == 0) {
                throw new RuntimeException("Downloaded file is empty or null");
            }

            logger.info("Successfully downloaded file: {} bytes, content-type: {}", fileData.length, contentType);

            Map<String, Object> result = new HashMap<>();
            result.put("data", fileData);
            result.put("contentType", contentType);
            return result;

        } catch (Exception e) {
            logger.error("Failed to download file from URL {}: {}", fileUrl, e.getMessage());
            throw new RuntimeException("Failed to download file from URL: " + fileUrl, e);
        }
    }

    /**
     * Unified method to process files (both uploaded files and downloaded bytes)
     */
    private Map<String, Object> processFile(String filename, byte[] fileData, String documentType, String prompt, String contentType) {
        Map<String, Object> fileResult = new HashMap<>();
        fileResult.put("filename", filename);
        fileResult.put("documentType", documentType);

        try {
            logger.info("Processing file: {} as type: {}", filename, documentType);

            // Use OcrService to handle PDF conversion or process images directly
            List<byte[]> fileImageDataList;

            if ("application/pdf".equalsIgnoreCase(contentType)) {
                // For PDFs, create a MultipartFile wrapper and use OcrService
                MultipartFile mockFile = new DownloadedFile(fileData, filename, contentType);
                fileImageDataList = ocrService.prepareFileForGemini(mockFile);
                logger.info("PDF converted to {} image(s)", fileImageDataList.size());
            } else {
                // For images, use directly
                fileImageDataList = List.of(fileData);
                logger.debug("Processing image directly");
            }

            if (fileImageDataList.isEmpty()) {
                fileResult.put("error", "Could not process file content.");
                return fileResult;
            }

            fileResult.put("pages", fileImageDataList.size());

            // Call Gemini API with converted images (use image/png for converted PDFs)
            String geminiAnalysis = geminiAiClient.callGeminiApi(prompt, fileImageDataList, "image/png");

            if (geminiAnalysis == null) {
                fileResult.put("error", "Gemini API returned no response for this file.");
            } else {
                Object processedResult = processGeminiResponse(geminiAnalysis, documentType);
                fileResult.put("analysis", processedResult);
                fileResult.put("success", true);
            }

        } catch (Exception e) {
            String errorMessage = "Error processing file: " + e.getMessage();
            fileResult.put("error", errorMessage);
            logger.error("Error processing file {}: {}", filename, e.getMessage(), e);
        }

        return fileResult;
    }

    private Object processGeminiResponse(String geminiAnalysis, String documentType) {
        if (geminiAnalysis == null || geminiAnalysis.trim().isEmpty()) {
            return "Gemini analysis failed or returned no content.";
        }

        logger.debug("Processing Gemini response for document type: {}", documentType);
        logger.debug("Raw response length: {}", geminiAnalysis.length());
        logger.debug("Raw response preview: {}",
                geminiAnalysis.substring(0, Math.min(RESPONSE_PREVIEW_LENGTH, geminiAnalysis.length())));

        // For general documents, return as plain text
        if ("general".equalsIgnoreCase(documentType)) {
            return OcrJsonUtils.cleanMarkdownJson(geminiAnalysis);
        }

        // For structured documents, try to extract JSON
        return OcrJsonUtils.extractJsonFromResponse(geminiAnalysis, objectMapper);
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", message);
        return ResponseEntity.status(status).body(errorResponse);
    }

    /**
     * Helper class to track processing statistics
     */
    private static class ProcessingStats {
        int totalFiles = 0;
        int processedFiles = 0;
    }

    // Add this class inside your OcrController
    private static class DownloadedFile implements MultipartFile {
        private final byte[] data;
        private final String originalFilename;
        private final String contentType;

        public DownloadedFile(byte[] data, String originalFilename, String contentType) {
            this.data = data;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
        }

        @Override public String getName() { return "file"; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return data == null || data.length == 0; }
        @Override public long getSize() { return data != null ? data.length : 0; }
        @Override public byte[] getBytes() { return data; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(data); }
        @Override public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            throw new UnsupportedOperationException("transferTo not supported");
        }
    }
}
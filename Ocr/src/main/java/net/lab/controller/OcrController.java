package net.lab.controller;

import net.lab.service.OcrGeminiAiClient;
import net.lab.service.OcrService;
import net.lab.util.OcrJsonUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    // Updated prompts to focus on TOTAL values and convert to ribu
    private static final Map<String, String> DOCUMENT_PROMPTS = Map.of(
            "ektp", "Find and extract the TOTAL value from this Indonesian identity card (e-KTP). If there is a total amount, fee, or cost mentioned, return only that number converted to ribu (thousands of rupiah). For example, if the total is 50,000 rupiah, return '50 ribu'. If no total is found, return 'No total found'.",

            "menu", "Find and extract the TOTAL value from this menu document. Look for any total price, grand total, or final amount. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 125,000 rupiah, return '125 ribu'. If no total is found, return 'No total found'.",

            "plan", "Find and extract the TOTAL value from this document. Look for any total amount, sum, or final calculation. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 2,500,000 rupiah, return '2500 ribu'. If no total is found, return 'No total found'.",

            "bankStatement", "Find and extract the final BALANCE or TOTAL from this bank statement. Look for the ending balance, final amount, or total balance. Return only that number converted to ribu (thousands of rupiah). For example, if the balance is 3,053,027 rupiah, return '3053 ribu'. If no total/balance is found, return 'No total found'.",

            "receipt", "Find and extract the TOTAL value from this receipt. Look for the total amount, grand total, or final price to pay. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 87,500 rupiah, return '87.5 ribu'. If no total is found, return 'No total found'.",

            "general", "Find and extract any TOTAL value from this document. Look for any total amount, sum, balance, or final calculation. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 450,000 rupiah, return '450 ribu'. If no total is found, return 'No total found'."
    );

    // Simplified DTO for request body
    public static class ProcessRequest {
        private String ektp;
        private String menu;
        private String plan;

        @JsonProperty("bankStatement")
        private String bankstatement;

        private String receipt;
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

        public String getReceipt() { return receipt; }
        public void setReceipt(String receipt) { this.receipt = receipt; }

        public String getGeneral() { return general; }
        public void setGeneral(String general) { this.general = general; }
    }

    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processDocuments(@RequestBody ProcessRequest request) {
        try {
            // Process the first non-null document URL found
            if (request.getEktp() != null && !request.getEktp().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getEktp(), "ektp"));
            }
            if (request.getMenu() != null && !request.getMenu().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getMenu(), "menu"));
            }
            if (request.getPlan() != null && !request.getPlan().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getPlan(), "plan"));
            }
            if (request.getBankstatement() != null && !request.getBankstatement().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getBankstatement(), "bankStatement"));
            }
            if (request.getReceipt() != null && !request.getReceipt().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getReceipt(), "receipt"));
            }
            if (request.getGeneral() != null && !request.getGeneral().trim().isEmpty()) {
                return ResponseEntity.ok(processDocumentFromUrl(request.getGeneral(), "general"));
            }

            return createErrorResponse("No document URL provided for processing.", HttpStatus.BAD_REQUEST);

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
     * Process a single document from URL and return the 3-field result directly
     */
    private Map<String, Object> processDocumentFromUrl(String documentUrl, String documentType) {
        Map<String, Object> result = new HashMap<>();
        result.put("documentType", documentType);

        String prompt = DOCUMENT_PROMPTS.get(documentType);
        if (prompt == null) {
            logger.error("No prompt defined for document type: {}", documentType);
            result.put("success", false);
            result.put("analysis", "Unsupported document type: " + documentType);
            return result;
        }

        try {
            logger.info("Processing {} document from URL: {}", documentType, documentUrl);

            // Download file from URL
            Map<String, Object> downloadResult = downloadFileFromUrl(documentUrl);
            byte[] fileData = (byte[]) downloadResult.get("data");
            String actualContentType = (String) downloadResult.get("contentType");

            // Process the file data directly
            return processFile(fileData, documentType, prompt, actualContentType);

        } catch (Exception e) {
            logger.error("Error processing {} from URL {}: {}", documentType, documentUrl, e.getMessage(), e);
            result.put("success", false);
            result.put("analysis", "Failed to process " + documentType + " from URL: " + e.getMessage());
            return result;
        }
    }

    /**
     * Download file from URL and detect content type
     */
    private Map<String, Object> downloadFileFromUrl(String fileUrl) {
        try {
            logger.info("Downloading file from URL: {}", fileUrl);

            String decodedUrl = java.net.URLDecoder.decode(fileUrl, java.nio.charset.StandardCharsets.UTF_8);
            logger.info("Decoded URL: {}", decodedUrl);

            ResponseEntity<byte[]> response = restTemplate.getForEntity(decodedUrl, byte[].class);
            byte[] fileData = response.getBody();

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
     * Process file and return only the 3 required fields
     */
    private Map<String, Object> processFile(byte[] fileData, String documentType, String prompt, String contentType) {
        Map<String, Object> result = new HashMap<>();
        result.put("documentType", documentType);

        try {
            logger.info("Processing file as type: {}", documentType);

            List<byte[]> fileImageDataList;

            if ("application/pdf".equalsIgnoreCase(contentType)) {
                MultipartFile mockFile = new DownloadedFile(fileData, documentType + "_from_url", contentType);
                fileImageDataList = ocrService.prepareFileForGemini(mockFile);
                logger.info("PDF converted to {} image(s)", fileImageDataList.size());
            } else {
                fileImageDataList = List.of(fileData);
                logger.debug("Processing image directly");
            }

            if (fileImageDataList.isEmpty()) {
                result.put("success", false);
                result.put("analysis", "Could not process file content.");
                return result;
            }

            String geminiAnalysis = geminiAiClient.callGeminiApi(prompt, fileImageDataList, "image/png");

            if (geminiAnalysis == null) {
                result.put("success", false);
                result.put("analysis", "Gemini API returned no response for this file.");
            } else {
                // For TOTAL value extraction, return the response directly as text
                String cleanedResponse = cleanAndFormatTotalResponse(geminiAnalysis);
                result.put("success", true);
                result.put("analysis", cleanedResponse);
            }

        } catch (Exception e) {
            String errorMessage = "Error processing file: " + e.getMessage();
            result.put("success", false);
            result.put("analysis", errorMessage);
            logger.error("Error processing file: {}", e.getMessage(), e);
        }

        return result;
    }

    /**
     * Clean and format the TOTAL response from Gemini
     */
    private String cleanAndFormatTotalResponse(String geminiAnalysis) {
        if (geminiAnalysis == null || geminiAnalysis.trim().isEmpty()) {
            return "No total found";
        }

        // Clean any markdown formatting
        String cleaned = OcrJsonUtils.cleanMarkdownJson(geminiAnalysis).trim();

        // Log the response for debugging
        logger.debug("Cleaned TOTAL response: {}", cleaned);

        return cleaned;
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", message);
        return ResponseEntity.status(status).body(errorResponse);
    }

    // DownloadedFile helper class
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
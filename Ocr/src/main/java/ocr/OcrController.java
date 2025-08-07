package ocr;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for OCR (Optical Character Recognition) operations.
 * Handles document processing requests and integrates with Gemini AI for text extraction.
 */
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

    /** Prompts for different document types mapped by document type key */
    private static final Map<String, String> DOCUMENT_PROMPTS = Map.of(
            "ektp", "Extract all the text that is visible in this Indonesian identity card (e-KTP). Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "menu", "Extract all the text that is visible in this menu document. Transcribe exactly what you see, including all menu items, prices, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "plan", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, tables, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "bankStatement", "Extract all the text that is visible in this bank statement document. Transcribe exactly what you see, including all transactions, dates, amounts, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "receipt", "Find and extract the TOTAL value from this receipt. Look for the total amount, grand total, or final price to pay. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 87,500 rupiah, return '87.5'. If no total is found, return 'No total found'.",
            "general", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document."
    );

    /** Document type checkers mapping document type to URL getter method */
    private static final Map<String, DocumentTypeChecker> DOCUMENT_TYPE_CHECKERS = Map.of(
            "ektp", request -> request.getEktp(),
            "menu", request -> request.getMenu(),
            "plan", request -> request.getPlan(),
            "bankStatement", request -> request.getBankstatement(),
            "receipt", request -> request.getReceipt(),
            "general", request -> request.getGeneral()
    );

    /**
     * Data Transfer Object for processing requests containing document URLs.
     */
    public static class ProcessRequest {
        private String ektp;
        private String menu;
        private String plan;

        @JsonProperty("bankStatement")
        private String bankstatement;

        private String receipt;
        private String general;

        /** Default constructor */
        public ProcessRequest() {}

        /** @return URL for e-KTP document processing */
        public String getEktp() { return ektp; }

        /** @param ektp URL for e-KTP document */
        public void setEktp(String ektp) { this.ektp = ektp; }

        /** @return URL for menu document processing */
        public String getMenu() { return menu; }

        /** @param menu URL for menu document */
        public void setMenu(String menu) { this.menu = menu; }

        /** @return URL for plan document processing */
        public String getPlan() { return plan; }

        /** @param plan URL for plan document */
        public void setPlan(String plan) { this.plan = plan; }

        /** @return URL for bank statement document processing */
        public String getBankstatement() { return bankstatement; }

        /** @param bankstatement URL for bank statement document */
        public void setBankstatement(String bankstatement) { this.bankstatement = bankstatement; }

        /** @return URL for receipt document processing */
        public String getReceipt() { return receipt; }

        /** @param receipt URL for receipt document */
        public void setReceipt(String receipt) { this.receipt = receipt; }

        /** @return URL for general document processing */
        public String getGeneral() { return general; }

        /** @param general URL for general document */
        public void setGeneral(String general) { this.general = general; }
    }

    /**
     * Functional interface for checking document type URLs.
     */
    @FunctionalInterface
    private interface DocumentTypeChecker {
        String getUrl(ProcessRequest request);
    }

    /**
     * Processes documents based on the provided URLs in the request.
     * Processes the first non-null document URL found in priority order.
     *
     * @param request Request containing document URLs for different document types.
     * @return ResponseEntity containing processing results with document type, success status, and analysis.
     */
    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processDocuments(@RequestBody ProcessRequest request) {
        try {
            // Process the first non-null document URL found
            for (Map.Entry<String, DocumentTypeChecker> entry : DOCUMENT_TYPE_CHECKERS.entrySet()) {
                String documentType = entry.getKey();
                String documentUrl = entry.getValue().getUrl(request);

                if (documentUrl != null && !documentUrl.trim().isEmpty()) {
                    return ResponseEntity.ok(processDocumentFromUrl(documentUrl, documentType));
                }
            }

            return createErrorResponse("No document URL provided for processing.", HttpStatus.BAD_REQUEST);

        } catch (Exception e) {
            logger.error("Unexpected error processing documents: {}", e.getMessage(), e);
            return createErrorResponse("An unexpected error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Health check endpoint to verify the service is running.
     *
     * @return ResponseEntity with status message.
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OCR API is running");
    }

    /**
     * Test endpoint for menu parsing functionality.
     * Uses a predefined test response to verify menu parsing logic.
     *
     * @return ResponseEntity containing parsed menu items and original text.
     */
    @GetMapping("/test-menu-parsing")
    public ResponseEntity<Map<String, Object>> testMenuParsing() {
        String testResponse = "Menu\nMakanan\nKHAS JAWA\n\nRujak cingur     Rp 50.000\nTahu campur      Rp 18.000\nLodho ayam       Rp 10.000\nTahu tek         Rp 13.000\nSoto Betawi      Rp 20.000\nSoto kudus       Rp 30.000\nGudeg            Rp 40.000\nIkan AsapManis   Rp 60.000\n\nMie Jakarta       Rp 15.000\nMie Udang Krispi  Rp 18.000\nNasi Gurih        Rp 10.000\nNasi Goreng Kampung Rp 13.000\nSoto Betawi      Rp 20.000\nBacem            Rp 18.000\nOpor Ayam        Rp 10.000\nIkan AsapManis   Rp 10.000\n\nby dandi rizki";

        List<Map<String, Object>> menuItems = parseMenuResponse(testResponse);

        Map<String, Object> result = new HashMap<>();
        result.put("documentType", "menu");
        result.put("success", true);
        result.put("analysis", menuItems);
        result.put("originalText", testResponse);

        return ResponseEntity.ok(result);
    }

    /**
     * Processes a single document from URL and returns the result.
     *
     * @param documentUrl URL of the document to process.
     * @param documentType Type of document being processed.
     * @return Map containing processing results with documentType, success status, and analysis.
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

            Map<String, Object> downloadResult = downloadFileFromUrl(documentUrl);
            byte[] fileData = (byte[]) downloadResult.get("data");
            String actualContentType = (String) downloadResult.get("contentType");

            return processFile(fileData, documentType, prompt, actualContentType);

        } catch (Exception e) {
            logger.error("Error processing {} from URL {}: {}", documentType, documentUrl, e.getMessage(), e);
            result.put("success", false);
            result.put("analysis", "Failed to process " + documentType + " from URL: " + e.getMessage());
            return result;
        }
    }

    /**
     * Downloads file from URL and detects content type.
     *
     * @param fileUrl URL of the file to download.
     * @return Map containing file data and content type.
     * @throws RuntimeException if download fails.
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
     * Processes file data and returns processing results.
     *
     * @param fileData Raw file data as byte array.
     * @param documentType Type of document being processed.
     * @param prompt Processing prompt for AI analysis.
     * @param contentType MIME type of the file.
     * @return Map containing processing results with success status and analysis.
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
                result.put("success", true);

                if ("plan".equalsIgnoreCase(documentType)) {
                    result.put("analysis", parsePlanResponse(geminiAnalysis));
                } else if ("menu".equalsIgnoreCase(documentType)) {
                    result.put("analysis", parseMenuResponse(geminiAnalysis));
                } else {
                    result.put("analysis", geminiAnalysis);
                }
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
     * Parses the plan response from Gemini AI and extracts structured data.
     * Uses regex patterns to extract specific fields from the response text.
     *
     * @param geminiResponse Raw response text from Gemini AI.
     * @return Map containing parsed plan data with default values for missing fields.
     */
    private Map<String, Object> parsePlanResponse(String geminiResponse) {
        Map<String, Object> planData = new HashMap<>();

        // Initialize with default values
        planData.put("bowlsSoldDaily", "");
        planData.put("latitude", "");
        planData.put("longitude", "");
        planData.put("radiusKm", "");
        planData.put("includeCompetition", false);
        planData.put("borrowAmount", "");
        planData.put("profitSharingPercentage", "");
        planData.put("reinvestProfitsPercentage", "");

        if (geminiResponse == null || geminiResponse.trim().isEmpty()) {
            return planData;
        }

        try {
            logger.info("=== PARSING GEMINI RESPONSE ===");
            logger.info("Raw response: {}", geminiResponse);
            logger.info("Response length: {}", geminiResponse.length());

            String response = geminiResponse;
            String[] lines = response.split("\\r?\\n");
            for (int i = 0; i < lines.length; i++) {
                logger.info("Line {}: '{}'", i, lines[i]);
            }

            // Pattern definitions for data extraction
            Map<String, String> patterns = Map.of(
                    "bowlsSoldDaily", "(?i).*bowls.*sold.*daily.*?[:\\s]+(\\d+)",
                    "latitude", "(?i).*latitude.*?[:\\s]+(-?\\d+\\.\\d+)",
                    "longitude", "(?i).*longitude.*?[:\\s]+(-?\\d+\\.\\d+)",
                    "radiusKm", "(?i).*radius.*?[:\\s]+(\\d+(?:\\.\\d+)?)",
                    "borrowAmount", "(?i).*amount.*borrow.*?[:\\s]+([\\d,]+)",
                    "profitSharingPercentage", "(?i).*shared.*investor.*?[:\\s]+(\\d+)%",
                    "reinvestProfitsPercentage", "(?i).*reinvest.*business.*?[:\\s]+(\\d+)%"
            );

            // Extract data using patterns
            for (Map.Entry<String, String> entry : patterns.entrySet()) {
                String field = entry.getKey();
                String pattern = entry.getValue();

                java.util.regex.Pattern compiledPattern = java.util.regex.Pattern.compile(pattern);
                java.util.regex.Matcher matcher = compiledPattern.matcher(response);

                if (matcher.find()) {
                    planData.put(field, matcher.group(1));
                    logger.info("Found {}: {}", field, matcher.group(1));
                } else {
                    logger.warn("Could not match {} pattern: {}", field, pattern);
                }
            }

            // Special handling for boolean competition field
            String competitionPattern = "(?i).*competition.*?[:\\s]*(true|false)";
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(competitionPattern);
            java.util.regex.Matcher matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("includeCompetition", Boolean.parseBoolean(matcher.group(1)));
                logger.info("Found includeCompetition: {}", matcher.group(1));
            } else {
                logger.warn("Could not match competition pattern: {}", competitionPattern);
            }

            logger.info("Final parsed data: {}", planData);
            logger.info("=== END PARSING ===");

        } catch (Exception e) {
            logger.error("Error parsing plan response: {}", e.getMessage(), e);
            planData.put("error", "Failed to parse plan data: " + e.getMessage());
        }

        return planData;
    }

    /**
     * Parses the menu response from Gemini AI and extracts dish names and prices.
     * Looks for lines matching "Name     Rp Price" format and extracts structured data.
     *
     * @param geminiResponse Raw response text from Gemini AI.
     * @return List of maps containing dishName and price for each menu item found.
     */
    private List<Map<String, Object>> parseMenuResponse(String geminiResponse) {
        List<Map<String, Object>> menuItems = new ArrayList<>();

        try {
            if (geminiResponse == null || geminiResponse.trim().isEmpty()) {
                return menuItems;
            }

            logger.info("=== PARSING MENU RESPONSE ===");
            logger.info("Raw response: {}", geminiResponse);

            String response = geminiResponse;
            String[] lines = response.split("\\r?\\n");

            String pricePattern = "(.+?)\\s+(Rp\\s*[\\d,\\.]+)\\s*$";
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(pricePattern, java.util.regex.Pattern.CASE_INSENSITIVE);

            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                // Skip header lines and short lines
                if (line.toLowerCase().contains("menu") ||
                        line.toLowerCase().contains("makanan") ||
                        line.toLowerCase().contains("khas") ||
                        line.toLowerCase().contains("by ") ||
                        line.length() < 5) {
                    continue;
                }

                java.util.regex.Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    String dishName = matcher.group(1).trim().replaceAll("\\s+", " ");
                    String rawPrice = matcher.group(2).trim();

                    if (dishName.length() < 3) {
                        continue;
                    }

                    // Clean price: remove "Rp", dots, and commas
                    String cleanPrice = rawPrice
                            .replaceAll("(?i)rp\\s*", "")
                            .replaceAll("\\.", "")
                            .replaceAll(",", "")
                            .trim();

                    Map<String, Object> menuItem = new HashMap<>();
                    menuItem.put("dishName", dishName);
                    menuItem.put("price", cleanPrice);
                    menuItems.add(menuItem);

                    logger.info("Found menu item: '{}' -> '{}' (cleaned from '{}')", dishName, cleanPrice, rawPrice);
                } else {
                    logger.debug("Line didn't match price pattern: '{}'", line);
                }
            }

            logger.info("Total menu items found: {}", menuItems.size());
            logger.info("=== END MENU PARSING ===");

        } catch (Exception e) {
            logger.error("Error parsing menu response: {}", e.getMessage(), e);
        }

        return menuItems;
    }

    /**
     * Creates an error response with the specified message and HTTP status.
     *
     * @param message Error message to include in the response.
     * @param status HTTP status code for the response.
     * @return ResponseEntity containing the error response.
     */
    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", message);
        return ResponseEntity.status(status).body(errorResponse);
    }

    /**
     * Helper class implementing MultipartFile for downloaded files.
     * Wraps downloaded byte data to be compatible with Spring's MultipartFile interface.
     */
    private static class DownloadedFile implements MultipartFile {
        private final byte[] data;
        private final String originalFilename;
        private final String contentType;

        /**
         * Creates a new DownloadedFile instance.
         *
         * @param data File data as byte array.
         * @param originalFilename Original filename of the file.
         * @param contentType MIME type of the file.
         */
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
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
    private static final Map<String, String> DOCUMENT_PROMPTS = Map.of(
            "ektp", "Extract all the text that is visible in this Indonesian identity card (e-KTP). Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "menu", "Extract all the text that is visible in this menu document. Transcribe exactly what you see, including all menu items, prices, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "plan", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, tables, and labels. Do not analyze or interpret the content, just read what is written on the document.",
            "bankStatement", "Extract all the text that is visible in this bank statement document. Transcribe exactly what you see, including all transactions, dates, amounts, descriptions, and any other text. Do not analyze or interpret the content, just read what is written on the document.",
            "receipt", "Find and extract the TOTAL value from this receipt. Look for the total amount, grand total, or final price to pay. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 87,500 rupiah, return '87.5'. If no total is found, return 'No total found'.",
            "general", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document."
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
                result.put("success", true);

                // Special handling for different document types
                if ("plan".equalsIgnoreCase(documentType)) {
                    result.put("analysis", parsePlanResponse(geminiAnalysis));
                } else if ("menu".equalsIgnoreCase(documentType)) {
                    result.put("analysis", parseMenuResponse(geminiAnalysis));
                } else {
                    // Just return the raw Gemini response for other document types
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
     * Parse the plan response and extract structured data
     */
    private Map<String, Object> parsePlanResponse(String geminiResponse) {
        Map<String, Object> planData = new HashMap<>();

        try {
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

            // Add extensive debug logging
            logger.info("=== PARSING GEMINI RESPONSE ===");
            logger.info("Raw response: {}", geminiResponse);
            logger.info("Response length: {}", geminiResponse.length());

            String response = geminiResponse;

            // Split into lines for easier debugging
            String[] lines = response.split("\\r?\\n");
            for (int i = 0; i < lines.length; i++) {
                logger.info("Line {}: '{}'", i, lines[i]);
            }

            // Use more flexible patterns with word boundaries and optional whitespace

            // Extract bowls sold daily - very flexible pattern
            String bowlsPattern = "(?i).*bowls.*sold.*daily.*?[:\\s]+(\\d+)";
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(bowlsPattern);
            java.util.regex.Matcher matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("bowlsSoldDaily", matcher.group(1));
                logger.info("Found bowlsSoldDaily: {}", matcher.group(1));
            } else {
                logger.warn("Could not match bowls pattern: {}", bowlsPattern);
            }

            // Extract latitude - very flexible pattern
            String latitudePattern = "(?i).*latitude.*?[:\\s]+(-?\\d+\\.\\d+)";
            pattern = java.util.regex.Pattern.compile(latitudePattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("latitude", matcher.group(1));
                logger.info("Found latitude: {}", matcher.group(1));
            } else {
                logger.warn("Could not match latitude pattern: {}", latitudePattern);
            }

            // Extract longitude - very flexible pattern
            String longitudePattern = "(?i).*longitude.*?[:\\s]+(-?\\d+\\.\\d+)";
            pattern = java.util.regex.Pattern.compile(longitudePattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("longitude", matcher.group(1));
                logger.info("Found longitude: {}", matcher.group(1));
            } else {
                logger.warn("Could not match longitude pattern: {}", longitudePattern);
            }

            // Extract radius - very flexible pattern
            String radiusPattern = "(?i).*radius.*?[:\\s]+(\\d+(?:\\.\\d+)?)";
            pattern = java.util.regex.Pattern.compile(radiusPattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("radiusKm", matcher.group(1));
                logger.info("Found radiusKm: {}", matcher.group(1));
            } else {
                logger.warn("Could not match radius pattern: {}", radiusPattern);
            }

            // Extract include competition - very flexible pattern
            String competitionPattern = "(?i).*competition.*?[:\\s]*(true|false)";
            pattern = java.util.regex.Pattern.compile(competitionPattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("includeCompetition", Boolean.parseBoolean(matcher.group(1)));
                logger.info("Found includeCompetition: {}", matcher.group(1));
            } else {
                logger.warn("Could not match competition pattern: {}", competitionPattern);
            }

            // Extract borrow amount - very flexible pattern
            String borrowPattern = "(?i).*amount.*borrow.*?[:\\s]+([\\d,]+)";
            pattern = java.util.regex.Pattern.compile(borrowPattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("borrowAmount", matcher.group(1));
                logger.info("Found borrowAmount: {}", matcher.group(1));
            } else {
                logger.warn("Could not match borrow amount pattern: {}", borrowPattern);
            }

            // Extract profit sharing percentage - very flexible pattern
            String profitSharingPattern = "(?i).*shared.*investor.*?[:\\s]+(\\d+)%";
            pattern = java.util.regex.Pattern.compile(profitSharingPattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("profitSharingPercentage", matcher.group(1));
                logger.info("Found profitSharingPercentage: {}", matcher.group(1));
            } else {
                logger.warn("Could not match profit sharing pattern: {}", profitSharingPattern);
            }

            // Extract reinvest profits percentage - very flexible pattern
            String reinvestPattern = "(?i).*reinvest.*business.*?[:\\s]+(\\d+)%";
            pattern = java.util.regex.Pattern.compile(reinvestPattern);
            matcher = pattern.matcher(response);
            if (matcher.find()) {
                planData.put("reinvestProfitsPercentage", matcher.group(1));
                logger.info("Found reinvestProfitsPercentage: {}", matcher.group(1));
            } else {
                logger.warn("Could not match reinvest pattern: {}", reinvestPattern);
            }

            logger.info("Final parsed data: {}", planData);
            logger.info("=== END PARSING ===");

        } catch (Exception e) {
            logger.error("Error parsing plan response: {}", e.getMessage(), e);
            planData.put("error", "Failed to parse plan data: " + e.getMessage());
        }

        return planData;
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

    /**
     * Parse the menu response and extract dish names and prices as an array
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

            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                // Skip header lines
                if (line.toLowerCase().contains("menu") ||
                        line.toLowerCase().contains("makanan") ||
                        line.toLowerCase().contains("khas") ||
                        line.toLowerCase().contains("by ") ||
                        line.length() < 5) {
                    continue;
                }

                // Try to match price patterns - specifically for "Name     Rp Price" format
                String pricePattern = "(.+?)\\s+(Rp\\s*[\\d,\\.]+)\\s*$";
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(pricePattern, java.util.regex.Pattern.CASE_INSENSITIVE);
                java.util.regex.Matcher matcher = pattern.matcher(line);

                if (matcher.find()) {
                    String dishName = matcher.group(1).trim();
                    String rawPrice = matcher.group(2).trim();

                    // Clean up the dish name (remove excessive whitespace)
                    dishName = dishName.replaceAll("\\s+", " ").trim();

                    // Skip if dish name is too short
                    if (dishName.length() < 3) {
                        continue;
                    }

                    // Clean up the price: remove "Rp" and dots
                    String cleanPrice = rawPrice
                            .replaceAll("(?i)rp\\s*", "") // Remove "Rp" (case insensitive)
                            .replaceAll("\\.", "")        // Remove dots
                            .replaceAll(",", "")          // Remove commas (in case there are any)
                            .trim();

                    Map<String, Object> menuItem = new HashMap<>();
                    menuItem.put("dishName", dishName);
                    menuItem.put("price", cleanPrice); // Now stores raw number like "50000"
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
            // Return empty list on error rather than throwing
        }

        return menuItems;
    }

    @GetMapping("/test-menu-parsing")
    public ResponseEntity<Map<String, Object>> testMenuParsing() {
        // Use your actual working response
        String testResponse = "Menu\nMakanan\nKHAS JAWA\n\nRujak cingur     Rp 50.000\nTahu campur      Rp 18.000\nLodho ayam       Rp 10.000\nTahu tek         Rp 13.000\nSoto Betawi      Rp 20.000\nSoto kudus       Rp 30.000\nGudeg            Rp 40.000\nIkan AsapManis   Rp 60.000\n\nMie Jakarta       Rp 15.000\nMie Udang Krispi  Rp 18.000\nNasi Gurih        Rp 10.000\nNasi Goreng Kampung Rp 13.000\nSoto Betawi      Rp 20.000\nBacem            Rp 18.000\nOpor Ayam        Rp 10.000\nIkan AsapManis   Rp 10.000\n\nby dandi rizki";

        List<Map<String, Object>> menuItems = parseMenuResponse(testResponse);

        Map<String, Object> result = new HashMap<>();
        result.put("documentType", "menu");
        result.put("success", true);
        result.put("analysis", menuItems);
        result.put("originalText", testResponse);

        return ResponseEntity.ok(result);
    }
}
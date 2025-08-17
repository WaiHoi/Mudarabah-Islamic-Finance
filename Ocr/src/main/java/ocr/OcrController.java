package ocr;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.ExampleObject;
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

// REST Controller for OCR operations with Gemini AI integration
@RestController
@RequestMapping("/ocr")
@Tag(name = "OCR", description = "Optical Character Recognition API for document processing")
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
            "receipt", "Find and extract the TOTAL value from this receipt. Look for the total amount, grand total, or final price to pay. Return only that number converted to ribu (thousands of rupiah). For example, if the total is 87,500 rupiah, return '87.5'. If no total found, return 'No total found'.",
            "general", "Extract all the text that is visible in this document. Transcribe exactly what you see, including all text, numbers, and labels. Do not analyze or interpret the content, just read what is written on the document."
    );

    // Document type checkers mapping
    private static final Map<String, DocumentTypeChecker> DOCUMENT_TYPE_CHECKERS = Map.of(
            "ektp", request -> request.getEktp(),
            "menu", request -> request.getMenu(),
            "plan", request -> request.getPlan(),
            "bankStatement", request -> request.getBankstatement(),
            "receipt", request -> request.getReceipt(),
            "general", request -> request.getGeneral()
    );

    // Data Transfer Object for processing requests containing document URLs
    public static class ProcessRequest {
        private String ektp;
        private String menu;
        private String plan;

        @JsonProperty("bankStatement")
        private String bankstatement;

        private String receipt;
        private String general;

        public ProcessRequest() {}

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

    // Functional interface for checking document type URLs
    @FunctionalInterface
    private interface DocumentTypeChecker {
        String getUrl(ProcessRequest request);
    }

    // Process documents from URLs
    @PostMapping("/process")
    @Operation(summary = "Process documents from URLs", description = "Processes documents from provided URLs using OCR and AI analysis")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Document processing request with URLs for different document types",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ProcessRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "EKTP Document Example",
                                    description = "Process Indonesian e-KTP identity card",
                                    value = """
                                    {
                                      "ektp": "https://cdn.n-tco.com/files/SMU-AHOI-DEMO/20250703181242/097fb0e54449c807802175904b9f23c1/ektp.jpeg"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Menu Document Example",
                                    description = "Process restaurant menu",
                                    value = """
                                    {
                                      "menu": "https://cdn.n-tco.com/files/SMU-AHOI-DEMO/20250711083948/c997d5013ccb50c4ec128f5427a791e0/menu.webp"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Bank Statement Document Example",
                                    description = "Process bank statement",
                                    value = """
                                    {
                                      "bankStatement": "https://cdn.n-tco.com/files/SMU-AHOI-DEMO/20250711084235/ed977c5b46a3c53085c05c6db908b864/bank%20statement.webp"
                                    }
                                    """
                            ),
                            @ExampleObject(
                                    name = "Operational Plan Document Example",
                                    description = "Operational plan statement",
                                    value = """
                                    {
                                      "plan": "https://cdn.n-tco.com/files/SMU-AHOI-DEMO/20250714184559/d878f741e1d083c1bf1be19d4d5df181/Operational%20Plan.pdf"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Document processed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Map.class),
                            examples = {@ExampleObject(
                                    name = "Successful OCR Response",
                                    description = "Sample successful response for EKTP OCR",
                                    value = """
                                            {
                                            "documentType": "ektp",
                                            "success": true,
                                            "analysis": "PROVINSI DKI JAKARTA\\nJAKARTA BARAT\\n\\nNIK                     : 3171234567890123\\nNama                    : MIRA SETIAWAN\\nTempat/Tgl Lahir        : JAKARTA, 18-02-1986\\nJenis Kelamin           : PEREMPUAN                 Gol. Darah : B\\nAlamat                  : JL. PASTI CEPAT A7/66\\nRT/RW                   : 007/008\\nKel/Desa                : PEGADUNGAN\\nKecamatan                : KALIDERES\\nAgama                   : ISLAM\\nStatus Perkawinan       : KAWIN\\nPekerjaan                : PEGAWAI SWASTA\\nKewarganegaraan         : WNI\\nBerlaku Hingga          : 22-02-2017\\n\\nJAKARTA BARAT\\n02-12-2012"
                                            }
                                    """
                            )}
                    )
            ),
            @ApiResponse(responseCode = "400",
                    description = "Bad request - No document URL provided",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Map.class),
                            examples = {@ExampleObject(
                                    name = "Error Response Example",
                                    description = "Sample error response for missing document URL",
                                    value = """
                                            {
                                            "error": "No document URL provided for processing."
                                            }
                                    """
                            )}
                    )
            ),
            @ApiResponse(responseCode = "500",
                    description = "Internal server error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Map.class),
                            examples = {@ExampleObject(
                                    name = "Error Response Example",
                                    description = "Sample error response for internal server errors",
                                    value = """
                                            {
                                              "error": "INTERNAL_ERROR",
                                              "message": "An unexpected error occurred. Please try again later.",
                                              "status": 500,
                                              "timestamp": 1755358248806
                                            }
                                    """
                            )}
                    )
            )
    })
    public ResponseEntity<Map<String, Object>> processDocuments(@RequestBody ProcessRequest request) {
        try {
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

    // Health check endpoint
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Verify that the OCR service is running")
    @ApiResponse(responseCode = "200", description = "Service is healthy")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("OCR API is running");
    }



    // Process document from URL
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

    // Download file from URL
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

    // Process file data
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

    // Parse plan response from Gemini AI
    private Map<String, Object> parsePlanResponse(String geminiResponse) {
        Map<String, Object> planData = new HashMap<>();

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

            Map<String, String> patterns = Map.of(
                    "bowlsSoldDaily", "(?i).*bowls.*sold.*daily.*?[:\\s]+(\\d+)",
                    "latitude", "(?i).*latitude.*?[:\\s]+(-?\\d+\\.\\d+)",
                    "longitude", "(?i).*longitude.*?[:\\s]+(-?\\d+\\.\\d+)",
                    "radiusKm", "(?i).*radius.*?[:\\s]+(\\d+(?:\\.\\d+)?)",
                    "borrowAmount", "(?i).*amount.*borrow.*?[:\\s]+([\\d,]+)",
                    "profitSharingPercentage", "(?i).*shared.*investor.*?[:\\s]+(\\d+)%",
                    "reinvestProfitsPercentage", "(?i).*reinvest.*business.*?[:\\s]+(\\d+)%"
            );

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

    // Parse menu response from Gemini AI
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

    // Create error response
    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", message);
        return ResponseEntity.status(status).body(errorResponse);
    }

    // Helper class for downloaded files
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
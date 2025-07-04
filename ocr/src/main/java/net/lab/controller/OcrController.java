package net.lab.controller;

import net.lab.service.GeminiAiClient;
import net.lab.service.OcrService;
import net.lab.util.JsonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ocr")
public class OcrController {

    private static final Logger logger = LoggerFactory.getLogger(OcrController.class);
    private static final int RESPONSE_PREVIEW_LENGTH = 200;

    @Autowired
    private OcrService ocrService;

    @Autowired
    private GeminiAiClient geminiAiClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    // Prompts for different document types
    private static final Map<String, String> DOCUMENT_PROMPTS = Map.of(
            "ektp", "Analyze this Indonesian identity card (e-KTP). Extract ALL information visible on the card. Return a JSON object with these fields: {\"nik\":\"value\", \"nama\":\"value\", \"tempatLahir\":\"value\", \"tanggalLahir\":\"value\", \"jenisKelamin\":\"value\", \"golonganDarah\":\"value\", \"alamat\":\"value\", \"rtRw\":\"value\", \"kelDesa\":\"value\", \"kecamatan\":\"value\", \"agama\":\"value\", \"statusPerkawinan\":\"value\", \"pekerjaan\":\"value\", \"kewarganegaraan\":\"value\", \"berlakuHingga\":\"value\", \"tempatDikeluarkan\":\"value\", \"tanggalDikeluarkan\":\"value\"}. Use the original Indonesian text. If not an e-KTP, return {\"error\":\"Not an Indonesian e-KTP\"}. Return ONLY the JSON, no markdown formatting.",
            "menu", "Analyze this food menu document. Extract each menu item with its price. Return a JSON array of objects with 'item' and 'price' fields. If no price is visible, use null. Example: [{\"item\":\"Nasi Goreng\",\"price\":\"25000\"},{\"item\":\"Mie Ayam\",\"price\":\"20000\"}]. If not a menu, return [{\"error\":\"Not a food menu\"}]. Return ONLY the JSON array, no markdown formatting.",
            "plan", "Analyze this restaurant operational plan document. Extract the 'number of portions/plates to be sold' and 'location of the shop'. Return a JSON object with structure: {\"numberOfPortions\":\"value\", \"shopLocation\":\"value\", \"insights\":{\"businessType\":\"value\", \"targetCapacity\":\"value\", \"operationalNotes\":\"value\"}}. Add any other relevant operational insights to the insights object. If not an operational plan, return {\"error\":\"Not a restaurant operational plan\"}. Return ONLY the JSON object, no markdown formatting.",
            "bankstatement", "Analyze this bank statement comprehensively for loan assessment. Extract transactions AND calculate financial metrics. Return a JSON object with this structure: {\"transactions\":[{\"date\":\"value\",\"transactionType\":\"value\",\"referenceNo\":\"value\",\"description\":\"value\",\"debit\":\"value\",\"credit\":\"value\",\"balance\":\"value\"}],\"financialAnalysis\":{\"totalIncome\":\"value\",\"totalExpenses\":\"value\",\"netCashFlow\":\"value\",\"averageDailyBalance\":\"value\",\"minimumBalance\":\"value\",\"maximumBalance\":\"value\",\"transactionVolume\":\"value\",\"incomeFrequency\":\"value\",\"expensePattern\":\"value\",\"salaryIncome\":\"value\",\"businessIncome\":\"value\",\"monthlyRecurringIncome\":\"value\",\"monthlyRecurringExpenses\":\"value\"},\"revenuePattern\":{\"incomeStability\":\"STABLE/IRREGULAR/VOLATILE\",\"primaryIncomeSource\":\"value\",\"incomeGrowthTrend\":\"INCREASING/STABLE/DECREASING\",\"seasonality\":\"value\"},\"loanAssessment\":{\"creditWorthiness\":\"EXCELLENT/GOOD/FAIR/POOR\",\"repaymentCapacity\":\"HIGH/MEDIUM/LOW\",\"financialStability\":\"HIGH/MEDIUM/LOW\",\"riskLevel\":\"LOW/MEDIUM/HIGH\",\"recommendedLoanAmount\":\"value\",\"suggestedInterestRate\":\"value\",\"repaymentTerm\":\"value\",\"collateralRequired\":\"YES/NO\",\"overallTrustScore\":\"1-10\",\"keyRiskFactors\":[\"factor1\",\"factor2\"],\"positiveIndicators\":[\"indicator1\",\"indicator2\"]}}. Use original Indonesian text for transactions but provide analysis in English. Calculate all metrics accurately. Return ONLY the JSON object, no markdown formatting.",
            "general", "Analyze this document and provide a summary of its key information. If it is not a document, state so. Return the response in plain text format."
    );

    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processDocuments(
            @RequestParam(value = "ektp", required = false) String ektpUrl,  // Changed from MultipartFile[] to String URL
            @RequestParam(value = "menu", required = false) MultipartFile[] menuFiles,
            @RequestParam(value = "plan", required = false) MultipartFile[] planFiles,
            @RequestParam(value = "bankstatement", required = false) MultipartFile[] bankStatementFiles,
            @RequestParam(value = "general", required = false) MultipartFile[] generalFiles) {

        try {
            Map<String, Object> response = new HashMap<>();
            Map<String, Object> results = new HashMap<>();
            ProcessingStats stats = new ProcessingStats();

            // Process EKTP from URL
            processEktpFromUrl(ektpUrl, results, stats);

            // Process other file types as before
            processFilesByType(menuFiles, "menu", results, stats);
            processFilesByType(planFiles, "plan", results, stats);
            processFilesByType(bankStatementFiles, "bankstatement", results, stats);
            processFilesByType(generalFiles, "general", results, stats);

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
     * Process EKTP from URL
     */
    private void processEktpFromUrl(String ektpUrl, Map<String, Object> results, ProcessingStats stats) {
        if (ektpUrl == null || ektpUrl.trim().isEmpty()) {
            return;
        }

        List<Map<String, Object>> typeResults = new ArrayList<>();
        String prompt = DOCUMENT_PROMPTS.get("ektp");

        try {
            stats.totalFiles++;

            logger.info("Processing EKTP from URL: {}", ektpUrl);

            // Download file from URL
            byte[] fileData = downloadFileFromUrl(ektpUrl);

            // Create a pseudo-filename from URL
            String filename = extractFilenameFromUrl(ektpUrl);

            Map<String, Object> fileResult = processIndividualFileFromBytes(fileData, filename, "ektp", prompt);
            typeResults.add(fileResult);

            if (fileResult.containsKey("success")) {
                stats.processedFiles++;
            }

        } catch (Exception e) {
            logger.error("Error processing EKTP from URL {}: {}", ektpUrl, e.getMessage(), e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("filename", ektpUrl);
            errorResult.put("documentType", "ektp");
            errorResult.put("error", "Failed to process EKTP from URL: " + e.getMessage());
            typeResults.add(errorResult);
        }

        results.put("ektp", typeResults);
    }

    /**
     * Download file from URL
     */
    private byte[] downloadFileFromUrl(String fileUrl) {
        try {
            logger.info("Downloading file from URL: {}", fileUrl);

            byte[] fileData = restTemplate.getForObject(fileUrl, byte[].class);

            if (fileData == null || fileData.length == 0) {
                throw new RuntimeException("Downloaded file is empty or null");
            }

            logger.info("Successfully downloaded file: {} bytes", fileData.length);
            return fileData;

        } catch (Exception e) {
            logger.error("Failed to download file from URL {}: {}", fileUrl, e.getMessage());
            throw new RuntimeException("Failed to download file from URL: " + fileUrl, e);
        }
    }

    /**
     * Extract filename from URL
     */
    private String extractFilenameFromUrl(String url) {
        try {
            String path = url.substring(url.lastIndexOf('/') + 1);
            if (path.contains("?")) {
                path = path.substring(0, path.indexOf('?'));
            }
            if (path.contains(".") && path.length() > 1) {
                return path;
            }
        } catch (Exception e) {
            // Ignore and use default
        }
        return "ektp_document.jpeg";
    }

    /**
     * Process individual file from byte array (for URL downloads)
     */
    private Map<String, Object> processIndividualFileFromBytes(byte[] fileData, String filename, String documentType, String prompt) {
        Map<String, Object> fileResult = new HashMap<>();
        fileResult.put("filename", filename);
        fileResult.put("documentType", documentType);

        try {
            logger.info("Processing downloaded file: {} as type: {}", filename, documentType);

            // Convert byte array to List<byte[]> format expected by OCR service
            List<byte[]> fileImageDataList = List.of(fileData);

            if (fileImageDataList.isEmpty()) {
                fileResult.put("error", "Could not process file content.");
                return fileResult;
            }

            fileResult.put("pages", fileImageDataList.size());

            // Determine content type based on file extension
            String contentType = determineContentType(filename);

            // Call Gemini API for this specific file
            String geminiAnalysis = geminiAiClient.callGeminiApi(prompt, fileImageDataList, contentType);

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

    /**
     * Determine content type from filename
     */
    private String determineContentType(String filename) {
        String lowerFilename = filename.toLowerCase();
        if (lowerFilename.endsWith(".jpg") || lowerFilename.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lowerFilename.endsWith(".png")) {
            return "image/png";
        } else if (lowerFilename.endsWith(".pdf")) {
            return "application/pdf";
        } else if (lowerFilename.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg"; // Default
    }

    private void processFilesByType(MultipartFile[] files, String documentType,
                                    Map<String, Object> results, ProcessingStats stats) {
        if (files == null || files.length == 0) {
            return;
        }

        List<Map<String, Object>> typeResults = new ArrayList<>();
        String prompt = DOCUMENT_PROMPTS.get(documentType);

        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue; // Skip empty files
            }

            stats.totalFiles++;
            Map<String, Object> fileResult = processIndividualFile(file, documentType, prompt);
            typeResults.add(fileResult);

            if (fileResult.containsKey("success")) {
                stats.processedFiles++;
            }
        }

        results.put(documentType, typeResults);
    }

    private Map<String, Object> processIndividualFile(MultipartFile file, String documentType, String prompt) {
        Map<String, Object> fileResult = new HashMap<>();
        fileResult.put("filename", file.getOriginalFilename());
        fileResult.put("documentType", documentType);

        try {
            logger.info("Processing file: {} as type: {}", file.getOriginalFilename(), documentType);

            // Prepare file content
            List<byte[]> fileImageDataList = ocrService.prepareFileForGemini(file);

            if (fileImageDataList.isEmpty()) {
                fileResult.put("error", "Could not process file content.");
                return fileResult;
            }

            fileResult.put("pages", fileImageDataList.size());

            // Call Gemini API for this specific file
            String geminiAnalysis = geminiAiClient.callGeminiApi(prompt, fileImageDataList, file.getContentType());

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
            logger.error("Error processing file {}: {}", file.getOriginalFilename(), e.getMessage(), e);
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
            return JsonUtils.cleanMarkdownJson(geminiAnalysis);
        }

        // For structured documents, try to extract JSON
        return JsonUtils.extractJsonFromResponse(geminiAnalysis, objectMapper);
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
}
package net.lab.controller;

import net.lab.service.ApiOrchestratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CLEAN Spring MVC controller - NO reactive code
 * Uses standard servlet-based Spring Boot patterns
 */
@RestController
@RequestMapping("/orchestrator")
@CrossOrigin(origins = "*")
public class MudarabahOrchestratorController {

    private static final Logger logger = LoggerFactory.getLogger(MudarabahOrchestratorController.class);

    @Autowired
    private ApiOrchestratorService orchestratorService;

    // Simple RestTemplate for OCR API calls
    private final RestTemplate restTemplate = new RestTemplate();

    // OCR API URL - adjust port as needed
    private final String OCR_API_URL = "http://localhost:8081/ocr/process";

    /**
     * Health check
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "Mudarabah Orchestrator");
        health.put("type", "Spring MVC Servlet");
        health.put("timestamp", java.time.Instant.now().toString());
        return ResponseEntity.ok(health);
    }

    /**
     * Simple test endpoint
     */
    @GetMapping("/test/simple")
    public ResponseEntity<Map<String, Object>> testSimple() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "OK");
        result.put("message", "Orchestrator is working");
        result.put("timestamp", java.time.Instant.now().toString());
        result.put("endpoints", Map.of(
                "health", "/orchestrator/health",
                "test-simple-post", "/orchestrator/test/simple-post",
                "test-multipart", "/orchestrator/test/multipart",
                "mudarabah-process", "/orchestrator/mudarabah/process",
                "ocr-process", "/orchestrator/ocr/process"
        ));
        return ResponseEntity.ok(result);
    }

    /**
     * Simple POST test
     */
    @PostMapping("/test/simple-post")
    public ResponseEntity<Map<String, Object>> testSimplePost(@RequestParam(required = false) String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "OK");
        result.put("message", message != null ? message : "No message provided");
        result.put("timestamp", java.time.Instant.now().toString());
        return ResponseEntity.ok(result);
    }

    /**
     * CLEAN multipart test - no reactive code
     */
    @PostMapping(value = "/test/multipart", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> testMultipart(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "text", required = false) String text) {

        logger.info("Testing multipart: file={}, text={}",
                file != null ? file.getOriginalFilename() : "null", text);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("hasFile", file != null && !file.isEmpty());
        result.put("filename", file != null ? file.getOriginalFilename() : null);
        result.put("fileSize", file != null ? file.getSize() : null);
        result.put("text", text);
        result.put("timestamp", java.time.Instant.now().toString());
        result.put("message", "Multipart test successful");

        return ResponseEntity.ok(result);
    }

    /**
     * NEW: Simple OCR API proxy endpoint
     */
    @PostMapping(value = "/ocr/process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> processOcr(
            @RequestPart(value = "ektp", required = false) MultipartFile ektp,
            @RequestPart(value = "menu", required = false) MultipartFile menu,
            @RequestPart(value = "bankstatement", required = false) MultipartFile bankstatement,
            @RequestPart(value = "plan", required = false) MultipartFile plan,
            @RequestPart(value = "general", required = false) MultipartFile general) {

        logger.info("Proxying OCR request: ektp={}, menu={}, bankstatement={}, plan={}, general={}",
                ektp != null ? ektp.getOriginalFilename() : "null",
                menu != null ? menu.getOriginalFilename() : "null",
                bankstatement != null ? bankstatement.getOriginalFilename() : "null",
                plan != null ? plan.getOriginalFilename() : "null",
                general != null ? general.getOriginalFilename() : "null");

        try {
            return callOcrApi(ektp, menu, bankstatement, plan, general);
        } catch (Exception e) {
            logger.error("Error calling OCR API: ", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "OCR processing failed: " + e.getMessage());
            errorResponse.put("timestamp", java.time.Instant.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * CLEAN Mudarabah process endpoint - now calls OCR API
     */
    @PostMapping(value = "/mudarabah/process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> processApplication(
            @RequestPart(value = "ektp", required = false) MultipartFile ektp,
            @RequestPart(value = "menu", required = false) MultipartFile menu,
            @RequestPart(value = "bankStatement", required = false) MultipartFile bankStatement,
            @RequestPart(value = "plan", required = false) MultipartFile plan,
            @RequestParam(value = "googleMapsLink", required = false) String googleMapsLink) {

        logger.info("Processing Mudarabah application: ektp={}, menu={}, bankStatement={}, plan={}, googleMapsLink={}",
                ektp != null ? ektp.getOriginalFilename() : "null",
                menu != null ? menu.getOriginalFilename() : "null",
                bankStatement != null ? bankStatement.getOriginalFilename() : "null",
                plan != null ? plan.getOriginalFilename() : "null",
                googleMapsLink);

        try {
            // Call OCR API for document processing
            ResponseEntity<Map<String, Object>> ocrResponse = callOcrApi(ektp, menu, bankStatement, plan, null);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("googleMapsLink", googleMapsLink);
            response.put("ocrResults", ocrResponse.getBody());
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error processing application: ", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Failed to process application: " + e.getMessage());
            errorResponse.put("timestamp", java.time.Instant.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * Simple method to call OCR API
     */
    private ResponseEntity<Map<String, Object>> callOcrApi(MultipartFile ektp, MultipartFile menu,
                                                           MultipartFile bankStatement, MultipartFile plan,
                                                           MultipartFile general) {
        try {
            // Prepare headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // Prepare multipart body
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            // Add files if they exist
            if (ektp != null && !ektp.isEmpty()) {
                body.add("ektp", createFileResource(ektp));
            }
            if (menu != null && !menu.isEmpty()) {
                body.add("menu", createFileResource(menu));
            }
            if (bankStatement != null && !bankStatement.isEmpty()) {
                body.add("bankstatement", createFileResource(bankStatement)); // Note: bankstatement not bankStatement
            }
            if (plan != null && !plan.isEmpty()) {
                body.add("plan", createFileResource(plan));
            }
            if (general != null && !general.isEmpty()) {
                body.add("general", createFileResource(general));
            }

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // Make the API call
            ResponseEntity<Map> response = restTemplate.postForEntity(OCR_API_URL, requestEntity, Map.class);

            return ResponseEntity.ok((Map<String, Object>) response.getBody());

        } catch (Exception e) {
            logger.error("Failed to call OCR API: {}", e.getMessage());
            throw new RuntimeException("OCR API call failed: " + e.getMessage(), e);
        }
    }

    /**
     * Helper to create file resource for multipart request
     */
    private ByteArrayResource createFileResource(MultipartFile file) {
        try {
            return new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
        } catch (Exception e) {
            throw new RuntimeException("Failed to read file: " + file.getOriginalFilename(), e);
        }
    }

    /**
     * Get API status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        try {
            List<ApiOrchestratorService.ApiStatus> apiStatuses = orchestratorService.getApiStatusesList();

            Map<String, Object> response = new HashMap<>();
            response.put("orchestratorService", "Mudarabah Orchestrator");
            response.put("totalApis", apiStatuses.size());
            response.put("runningApis", apiStatuses.stream()
                    .mapToLong(s -> "RUNNING".equals(s.getStatus()) ? 1 : 0).sum());
            response.put("apis", apiStatuses);
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(createErrorResponse("Failed to get status: " + e.getMessage()));
        }
    }

    /**
     * Health check all APIs
     */
    @GetMapping("/health/all")
    public ResponseEntity<Map<String, Object>> healthCheckAll() {
        try {
            List<Map<String, Object>> healthResults = orchestratorService.performHealthCheckAll();

            Map<String, Object> response = new HashMap<>();
            response.put("orchestrator", "UP");
            response.put("apiHealthChecks", healthResults);
            response.put("timestamp", java.time.Instant.now().toString());

            long healthyCount = healthResults.stream()
                    .mapToLong(result -> "UP".equals(result.get("status")) ? 1 : 0).sum();

            response.put("summary", Map.of(
                    "total", healthResults.size(),
                    "healthy", healthyCount,
                    "unhealthy", healthResults.size() - healthyCount
            ));

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(createErrorResponse("Health check failed: " + e.getMessage()));
        }
    }

    /**
     * Start specific API
     */
    @PostMapping("/api/{apiName}/start")
    public ResponseEntity<Map<String, Object>> startApi(@PathVariable String apiName) {
        try {
            boolean success = orchestratorService.startSpecificApiSync(apiName);

            Map<String, Object> response = new HashMap<>();
            response.put("api", apiName);
            response.put("action", "start");
            response.put("success", success);
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(createErrorResponse("Failed to start " + apiName + ": " + e.getMessage()));
        }
    }

    /**
     * Stop specific API
     */
    @PostMapping("/api/{apiName}/stop")
    public ResponseEntity<Map<String, Object>> stopApi(@PathVariable String apiName) {
        try {
            boolean success = orchestratorService.stopSpecificApiSync(apiName);

            Map<String, Object> response = new HashMap<>();
            response.put("api", apiName);
            response.put("action", "stop");
            response.put("success", success);
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(createErrorResponse("Failed to stop " + apiName + ": " + e.getMessage()));
        }
    }

    /**
     * Restart specific API
     */
    @PostMapping("/api/{apiName}/restart")
    public ResponseEntity<Map<String, Object>> restartApi(@PathVariable String apiName) {
        try {
            boolean success = orchestratorService.restartSpecificApiSync(apiName);

            Map<String, Object> response = new HashMap<>();
            response.put("api", apiName);
            response.put("action", "restart");
            response.put("success", success);
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(createErrorResponse("Failed to restart " + apiName + ": " + e.getMessage()));
        }
    }

    /**
     * Get API logs
     */
    @GetMapping("/api/{apiName}/logs")
    public ResponseEntity<Map<String, Object>> getApiLogs(
            @PathVariable String apiName,
            @RequestParam(defaultValue = "-1") int lines) {  // Use -1 as "all lines" signal

        try {
            List<String> logs;

            if (lines == -1) {
                // Default behavior: get ALL lines
                logs = orchestratorService.getAllLinesForced(apiName);
            } else {
                // Specific count requested
                logs = orchestratorService.getApiLogsSync(apiName, lines);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("api", apiName);
            response.put("logs", logs);
            response.put("totalLines", logs.size());
            response.put("requestedLines", lines == -1 ? "ALL" : lines);
            response.put("timestamp", java.time.Instant.now().toString());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(
                    createErrorResponse("Failed to get logs for " + apiName + ": " + e.getMessage()));
        }
    }


    /**
     * Helper to create error responses
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", message);
        error.put("timestamp", java.time.Instant.now().toString());
        return error;
    }
}
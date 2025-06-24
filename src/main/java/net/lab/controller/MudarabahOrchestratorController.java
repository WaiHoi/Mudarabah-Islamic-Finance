package net.lab.controller;

import net.lab.service.ApiOrchestratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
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
                "mudarabah-process", "/orchestrator/mudarabah/process"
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
     * CLEAN Mudarabah process endpoint - no reactive code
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
            Map<String, Object> response = orchestratorService.processApplicationServlet(
                    ektp, menu, bankStatement, plan, googleMapsLink);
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
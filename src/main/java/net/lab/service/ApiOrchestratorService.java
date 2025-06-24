package net.lab.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;

/**
 * CLEAN Spring MVC service for managing API lifecycle.
 * Uses RestTemplate and synchronous operations - NO reactive code.
 */
@Service
public class ApiOrchestratorService {

    private static final Logger logger = LoggerFactory.getLogger(ApiOrchestratorService.class);

    private final RestTemplate restTemplate;
    private final Map<String, Process> runningProcesses = new ConcurrentHashMap<>();
    private final List<ApiConfig> apiConfigs = new ArrayList<>();

    @Value("${java.executable:java}")
    private String javaExecutable;

    @Value("${apis.startup.delay:5}")
    private int startupDelaySeconds;

    public ApiOrchestratorService() {
        this.restTemplate = new RestTemplate();

        // Configure your APIs
        apiConfigs.add(new ApiConfig("gemini-ocr-api", "GeminiOcr-3.2.5.jar", 8081, "/ocr"));
        apiConfigs.add(new ApiConfig("restaurant-analyzer-api", "RestaurantAnalyzer-3.4.5.jar", 8082, "/restaurantAnalyzer"));
        apiConfigs.add(new ApiConfig("cost-per-meal-api", "CostPerMeal-3.5.0.jar", 8083, "/costPerMeal"));
        apiConfigs.add(new ApiConfig("location-analyzer-api", "LocationAnalyzer-3.5.0.jar", 8084, "/locationAnalyzer"));
        apiConfigs.add(new ApiConfig("mudarabah-api", "Mudarabah-API-3.2.5.jar", 8085, "/mudarabah"));
        apiConfigs.add(new ApiConfig("tokopedia-api", "Tokopedia-3.4.5.jar", 8090, ""));
    }

    /**
     * Start all APIs when application is ready
     */
    @EventListener(ApplicationReadyEvent.class)
    public void startAllApis() {
        logger.info("Starting API orchestration - launching {} APIs", apiConfigs.size());

        CompletableFuture.runAsync(() -> {
            for (ApiConfig config : apiConfigs) {
                try {
                    startApiSync(config);
                    Thread.sleep(startupDelaySeconds * 1000L);
                } catch (Exception e) {
                    logger.error("Failed to start {}: ", config.getName(), e);
                }
            }

            // Health check after startup
            try {
                Thread.sleep(20000);
                performHealthCheckAll();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /**
     * Start a single API synchronously
     */
    private boolean startApiSync(ApiConfig config) {
        try {
            logger.info("Starting {}", config.getName());

            String jarPath = getJarPath(config.getJarFileName());
            if (jarPath == null || !new File(jarPath).exists()) {
                logger.error("JAR file not found: {}", jarPath);
                return false;
            }

            new File("logs").mkdirs();

            ProcessBuilder processBuilder = new ProcessBuilder(
                    javaExecutable,
                    "-Xmx512m",
                    "-Dserver.port=" + config.getPort(),
                    "-jar",
                    jarPath
            );

            processBuilder.redirectOutput(new File("logs/" + config.getName() + ".log"));
            processBuilder.redirectError(new File("logs/" + config.getName() + "_error.log"));

            Process process = processBuilder.start();
            runningProcesses.put(config.getName(), process);

            logger.info("{} started on port {} (PID: {})",
                    config.getName(), config.getPort(), process.pid());
            return true;

        } catch (Exception e) {
            logger.error("Failed to start {}: ", config.getName(), e);
            return false;
        }
    }

    /**
     * Find JAR file path
     */
    private String getJarPath(String jarFileName) {
        // Try multiple locations
        String[] searchPaths = {
                "WEB-INF/libs/" + jarFileName,
                "libs/" + jarFileName,
                jarFileName,
                "../" + jarFileName
        };

        for (String path : searchPaths) {
            try {
                // Try classpath first
                URL resource = getClass().getClassLoader().getResource(path);
                if (resource != null) {
                    return new File(resource.toURI()).getAbsolutePath();
                }

                // Try filesystem
                File file = new File(path);
                if (file.exists()) {
                    return file.getAbsolutePath();
                }
            } catch (Exception e) {
                // Continue to next path
            }
        }

        logger.error("Could not locate JAR: {}", jarFileName);
        return null;
    }

    /**
     * CLEAN: Process Mudarabah application using standard Spring MVC
     */
    public Map<String, Object> processApplicationServlet(
            MultipartFile ektp, MultipartFile menu, MultipartFile bankStatement,
            MultipartFile plan, String googleMapsLink) {

        // Check if Mudarabah API is running
        if (!isApiRunning("mudarabah-api")) {
            return createErrorResponse("Main Mudarabah API is not running");
        }

        logger.info("Processing Mudarabah application through orchestrator");

        try {
            // Build multipart request
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            // Add string parameter
            if (googleMapsLink != null && !googleMapsLink.trim().isEmpty()) {
                body.add("googleMapsLink", googleMapsLink);
                logger.debug("Added googleMapsLink: {}", googleMapsLink);
            }

            // Add files
            addFileToBody(body, "ektp", ektp);
            addFileToBody(body, "menu", menu);
            addFileToBody(body, "bankStatement", bankStatement);
            addFileToBody(body, "plan", plan);

            // Create request
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // Call Mudarabah API
            String url = "http://localhost:8085/mudarabah/process";
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, requestEntity, Map.class);

            logger.info("Successfully proxied request to Mudarabah API");
            return response.getBody();

        } catch (Exception e) {
            logger.error("Error calling Mudarabah API: ", e);
            return createErrorResponse("Failed to process application: " + e.getMessage());
        }
    }

    /**
     * Helper to add file to multipart body
     */
    private void addFileToBody(MultiValueMap<String, Object> body, String paramName, MultipartFile file) {
        if (file != null && !file.isEmpty()) {
            try {
                ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
                    @Override
                    public String getFilename() {
                        return file.getOriginalFilename();
                    }
                };
                body.add(paramName, resource);
                logger.debug("Added {} file: {}", paramName, file.getOriginalFilename());
            } catch (IOException e) {
                logger.error("Error reading file {}: ", paramName, e);
            }
        }
    }

    /**
     * Check if specific API is running
     */
    private boolean isApiRunning(String apiName) {
        Process process = runningProcesses.get(apiName);
        return process != null && process.isAlive();
    }

    /**
     * Create error response
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", message);
        error.put("timestamp", java.time.Instant.now().toString());
        return error;
    }

    /**
     * Get API statuses (synchronous)
     */
    public List<ApiStatus> getApiStatusesList() {
        List<ApiStatus> statuses = new ArrayList<>();

        for (ApiConfig config : apiConfigs) {
            Process process = runningProcesses.get(config.getName());
            boolean isRunning = process != null && process.isAlive();

            statuses.add(new ApiStatus(
                    config.getName(),
                    config.getPort(),
                    config.getContextPath(),
                    isRunning ? "RUNNING" : "STOPPED",
                    isRunning ? process.pid() : 0
            ));
        }

        return statuses;
    }

    /**
     * Health check all APIs (synchronous)
     */
    public List<Map<String, Object>> performHealthCheckAll() {
        List<Map<String, Object>> results = new ArrayList<>();

        for (ApiConfig config : apiConfigs) {
            results.add(checkApiHealth(config));
        }

        return results;
    }

    /**
     * Check health of single API
     */
    private Map<String, Object> checkApiHealth(ApiConfig config) {
        String healthUrl = "http://localhost:" + config.getPort() + config.getContextPath() + "/health";

        try {
            ResponseEntity<String> response = restTemplate.getForEntity(healthUrl, String.class);

            Map<String, Object> result = new HashMap<>();
            result.put("api", config.getName());
            result.put("status", "UP");
            result.put("url", healthUrl);
            result.put("response", response.getBody());
            return result;

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("api", config.getName());
            result.put("status", "DOWN");
            result.put("url", healthUrl);
            result.put("error", e.getMessage());
            return result;
        }
    }

    /**
     * Start specific API (synchronous)
     */
    public boolean startSpecificApiSync(String apiName) {
        ApiConfig config = findApiConfig(apiName);
        if (config == null) {
            logger.error("API not found: {}", apiName);
            return false;
        }

        if (isApiRunning(apiName)) {
            logger.info("API {} is already running", apiName);
            return true;
        }

        return startApiSync(config);
    }

    /**
     * Stop specific API (synchronous)
     */
    public boolean stopSpecificApiSync(String apiName) {
        Process process = runningProcesses.get(apiName);
        if (process == null) {
            logger.warn("No process found for API: {}", apiName);
            return false;
        }

        try {
            logger.info("Stopping API: {}", apiName);
            process.destroy();

            if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
                logger.warn("Forcing termination: {}", apiName);
                process.destroyForcibly();
            }

            runningProcesses.remove(apiName);
            logger.info("API stopped: {}", apiName);
            return true;

        } catch (Exception e) {
            logger.error("Error stopping API {}: ", apiName, e);
            return false;
        }
    }

    /**
     * Restart specific API (synchronous)
     */
    public boolean restartSpecificApiSync(String apiName) {
        if (stopSpecificApiSync(apiName)) {
            try {
                Thread.sleep(2000);
                return startSpecificApiSync(apiName);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    /**
     * Get API logs (synchronous)
     */
    public List<String> getApiLogsSync(String apiName, int lines) {
        try {
            Path logPath = Path.of("logs/" + apiName + ".log");
            if (!Files.exists(logPath)) {
                return List.of("Log file not found: " + logPath);
            }

            List<String> allLines = Files.readAllLines(logPath);
            if (allLines.size() <= lines) {
                return allLines;
            } else {
                return allLines.subList(allLines.size() - lines, allLines.size());
            }

        } catch (Exception e) {
            logger.error("Error reading logs for {}: ", apiName, e);
            return List.of("Error reading log file: " + e.getMessage());
        }
    }

    /**
     * Find API config by name
     */
    private ApiConfig findApiConfig(String apiName) {
        return apiConfigs.stream()
                .filter(c -> c.getName().equals(apiName))
                .findFirst()
                .orElse(null);
    }

    /**
     * Stop all APIs on shutdown
     */
    @PreDestroy
    public void stopAllApis() {
        logger.info("Shutting down all APIs...");

        for (Map.Entry<String, Process> entry : runningProcesses.entrySet()) {
            try {
                String apiName = entry.getKey();
                Process process = entry.getValue();

                logger.info("Stopping {} (PID: {})", apiName, process.pid());
                process.destroy();

                if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }

            } catch (Exception e) {
                logger.error("Error stopping process: ", e);
            }
        }

        runningProcesses.clear();
        logger.info("All APIs stopped");
    }

    /**
     * Simple method that ALWAYS returns all lines (no conditions)
     */
    public List<String> getAllLinesForced(String apiName) {
        try {
            Path logPath = Path.of("logs/" + apiName + ".log");

            if (!Files.exists(logPath)) {
                logger.warn("Log file not found: {}", logPath);
                return List.of("Log file not found: " + logPath);
            }

            List<String> allLines = Files.readAllLines(logPath);
            logger.info("FORCED ALL LINES: Read {} lines from {}", allLines.size(), apiName);

            return allLines;

        } catch (Exception e) {
            logger.error("Error reading all lines for {}: ", apiName, e);
            return List.of("Error reading log file: " + e.getMessage());
        }
    }


    // Configuration classes
    private static class ApiConfig {
        private final String name;
        private final String jarFileName;
        private final int port;
        private final String contextPath;

        public ApiConfig(String name, String jarFileName, int port, String contextPath) {
            this.name = name;
            this.jarFileName = jarFileName;
            this.port = port;
            this.contextPath = contextPath;
        }

        public String getName() { return name; }
        public String getJarFileName() { return jarFileName; }
        public int getPort() { return port; }
        public String getContextPath() { return contextPath; }
    }

    public static class ApiStatus {
        private final String name;
        private final int port;
        private final String contextPath;
        private final String status;
        private final long pid;

        public ApiStatus(String name, int port, String contextPath, String status, long pid) {
            this.name = name;
            this.port = port;
            this.contextPath = contextPath;
            this.status = status;
            this.pid = pid;
        }

        public String getName() { return name; }
        public int getPort() { return port; }
        public String getContextPath() { return contextPath; }
        public String getStatus() { return status; }
        public long getPid() { return pid; }
        public String getUrl() { return "http://localhost:" + port + contextPath; }
    }
}
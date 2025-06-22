package net.lab.controller;

import net.lab.service.ApiOrchestratorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * Reactive controller for Mudarabah Orchestrator using WebFlux
 * Handles all API orchestration with reactive programming
 */
@RestController
@RequestMapping("/orchestrator")
@CrossOrigin(origins = "*")
public class MudarabahOrchestratorController {

    @Autowired
    private ApiOrchestratorService orchestratorService;

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public Mono<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "Mudarabah Orchestrator");
        health.put("type", "WebFlux Reactive");
        health.put("timestamp", java.time.Instant.now().toString());

        return Mono.just(health);
    }

    /**
     * Get status of all managed APIs (reactive)
     */
    @GetMapping("/status")
    public Mono<Map<String, Object>> getStatus() {
        return orchestratorService.getApiStatuses()
                .collectList()
                .map(apiStatuses -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("orchestratorService", "Mudarabah Orchestrator");
                    response.put("totalApis", apiStatuses.size());
                    response.put("runningApis", apiStatuses.stream()
                            .mapToLong(s -> "RUNNING".equals(s.getStatus()) ? 1 : 0).sum());
                    response.put("apis", apiStatuses);
                    response.put("timestamp", java.time.Instant.now().toString());
                    return response;
                });
    }

    /**
     * Get detailed information about the orchestrator setup
     */
    @GetMapping("/info")
    public Mono<Map<String, Object>> getInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("application", "Mudarabah Orchestrator");
        info.put("version", "1.0.0");
        info.put("type", "WebFlux Reactive");
        info.put("description", "Reactive orchestrator for all Mudarabah microservices");

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("OCR API", "http://localhost:8081/ocr");
        endpoints.put("Employment API", "http://localhost:8082/restaurantAnalyzer");
        endpoints.put("Dish Cost API", "http://localhost:8083/costPerMeal");
        endpoints.put("Location API", "http://localhost:8084/locationAnalyzer");
        endpoints.put("Main Mudarabah API", "http://localhost:8085/mudarabah");
        endpoints.put("Tokopedia API", "http://localhost:8090/search/tokopedia");

        info.put("managedServices", endpoints);
        info.put("orchestratorEndpoints", Map.of(
                "Health Check", "/orchestrator/health",
                "Service Status", "/orchestrator/status",
                "API Information", "/orchestrator/info",
                "Process Mudarabah", "/orchestrator/mudarabah/process"
        ));

        return Mono.just(info);
    }

    /**
     * Reactive endpoint to process Mudarabah application
     * This proxies to the main Mudarabah API with reactive handling
     */
    @PostMapping(value = "/mudarabah/process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<Map<String, Object>> processApplication(
            @RequestPart(value = "ektp", required = false) Mono<FilePart> ektp,
            @RequestPart(value = "menu", required = false) Mono<FilePart> menu,
            @RequestPart(value = "bankStatement", required = false) Mono<FilePart> bankStatement,
            @RequestPart(value = "plan", required = false) Mono<FilePart> plan,
            @RequestParam(value = "googleMapsLink", required = false) String googleMapsLink) {

        return orchestratorService.processApplicationReactive(ektp, menu, bankStatement, plan, googleMapsLink);
    }

    /**
     * Reactive health check for all APIs
     */
    @GetMapping("/health/all")
    public Mono<Map<String, Object>> healthCheckAll() {
        return orchestratorService.performHealthCheckAll()
                .collectList()
                .map(healthResults -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("orchestrator", "UP");
                    response.put("apiHealthChecks", healthResults);
                    response.put("timestamp", java.time.Instant.now().toString());

                    long healthyCount = healthResults.stream()
                            .mapToLong(result -> "UP".equals(((Map<?, ?>) result).get("status")) ? 1 : 0)
                            .sum();

                    response.put("summary", Map.of(
                            "total", healthResults.size(),
                            "healthy", healthyCount,
                            "unhealthy", healthResults.size() - healthyCount
                    ));

                    return response;
                });
    }

    /**
     * Start a specific API
     */
    @PostMapping("/api/{apiName}/start")
    public Mono<Map<String, Object>> startApi(@PathVariable String apiName) {
        return orchestratorService.startSpecificApi(apiName)
                .map(success -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("api", apiName);
                    response.put("action", "start");
                    response.put("success", success);
                    response.put("timestamp", java.time.Instant.now().toString());
                    return response;
                });
    }

    /**
     * Stop a specific API
     */
    @PostMapping("/api/{apiName}/stop")
    public Mono<Map<String, Object>> stopApi(@PathVariable String apiName) {
        return orchestratorService.stopSpecificApi(apiName)
                .map(success -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("api", apiName);
                    response.put("action", "stop");
                    response.put("success", success);
                    response.put("timestamp", java.time.Instant.now().toString());
                    return response;
                });
    }

    /**
     * Restart a specific API
     */
    @PostMapping("/api/{apiName}/restart")
    public Mono<Map<String, Object>> restartApi(@PathVariable String apiName) {
        return orchestratorService.restartSpecificApi(apiName)
                .map(success -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("api", apiName);
                    response.put("action", "restart");
                    response.put("success", success);
                    response.put("timestamp", java.time.Instant.now().toString());
                    return response;
                });
    }

    /**
     * Get logs for a specific API
     */
    @GetMapping("/api/{apiName}/logs")
    public Mono<Map<String, Object>> getApiLogs(@PathVariable String apiName,
                                                @RequestParam(defaultValue = "100") int lines) {
        return orchestratorService.getApiLogs(apiName, lines)
                .map(logs -> {
                    Map<String, Object> response = new HashMap<>();
                    response.put("api", apiName);
                    response.put("logs", logs);
                    response.put("lines", lines);
                    response.put("timestamp", java.time.Instant.now().toString());
                    return response;
                });
    }
}
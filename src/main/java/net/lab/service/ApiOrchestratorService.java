package net.lab.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Reactive service that manages the lifecycle of all 5 JAR API applications using WebFlux.
 * Starts them when the orchestrator starts and provides reactive communication.
 */
@Service
public class ApiOrchestratorService {

    private static final Logger logger = LoggerFactory.getLogger(ApiOrchestratorService.class);

    @Autowired
    private WebClient webClient;

    private final Map<String, Process> runningProcesses = new ConcurrentHashMap<>();
    private final List<ApiConfig> apiConfigs = new ArrayList<>();

    @Value("${java.executable:java}")
    private String javaExecutable;

    @Value("${apis.startup.delay:5}")
    private int startupDelaySeconds;

    public ApiOrchestratorService() {
        // Configure your 5 APIs here - update paths and ports according to your setup
        apiConfigs.add(new ApiConfig("ocr-api", "gemini-ocr-api-0.0.1-SNAPSHOT.jar", 8081, "/ocr"));
        apiConfigs.add(new ApiConfig("employment-api", "RestaurantAnalyzer-1.0.0-SNAPSHOT.jar", 8082, "/restaurantAnalyzer"));
        apiConfigs.add(new ApiConfig("dish-cost-api", "CostPerMeal-0.0.1-SNAPSHOT.jar", 8083, "/costPerMeal"));
        apiConfigs.add(new ApiConfig("location-api", "LocationAnalyzer-0.0.1-SNAPSHOT.jar", 8084, "/locationAnalyzer"));
        apiConfigs.add(new ApiConfig("mudarabah-api", "Mudarabah-API-0.0.1-SNAPSHOT.jar", 8085, "/mudarabah"));
        apiConfigs.add(new ApiConfig("tokopedia-api", "tokopedia-0.0.1-SNAPSHOT.jar", 8090, "/search/tokopedia"));
    }

    /**
     * Start all APIs when the orchestrator application is ready
     */
    @EventListener(ApplicationReadyEvent.class)
    public void startAllApis() {
        logger.info("Starting API orchestration - launching {} APIs", apiConfigs.size());

        Flux.fromIterable(apiConfigs)
                .delayElements(Duration.ofSeconds(startupDelaySeconds))
                .flatMap(this::startApiReactive)
                .doOnComplete(() -> {
                    logger.info("All APIs startup initiated");
                    // Schedule health verification after all APIs have had time to start
                    Mono.delay(Duration.ofSeconds(20))
                            .then(verifyApisHealthReactive())
                            .subscribe();
                })
                .subscribe();
    }

    /**
     * Reactively start a single API as a separate process
     */
    private Mono<Boolean> startApiReactive(ApiConfig config) {
        return Mono.fromCallable(() -> {
            try {
                logger.info("Starting {}", config.getName());

                String jarPath = getJarPath(config.getJarFileName());

                if (!new File(jarPath).exists()) {
                    logger.error("JAR file not found: {}", jarPath);
                    return false;
                }

                // Create logs directory
                new File("logs").mkdirs();

                // Build the command to start the JAR
                ProcessBuilder processBuilder = new ProcessBuilder(
                        javaExecutable,
                        "-Xmx512m",
                        "-Dserver.port=" + config.getPort(),
                        "-Dspring.profiles.active=production",
                        "-jar",
                        jarPath
                );

                // Set environment variables
                processBuilder.environment().put("SERVER_PORT", String.valueOf(config.getPort()));

                // Redirect output to log files
                processBuilder.redirectOutput(new File("logs/" + config.getName() + ".log"));
                processBuilder.redirectError(new File("logs/" + config.getName() + "_error.log"));

                // Start the process
                Process process = processBuilder.start();
                runningProcesses.put(config.getName(), process);

                logger.info("{} started on port {} (PID: {})",
                        config.getName(), config.getPort(), process.pid());

                return true;
            } catch (Exception e) {
                logger.error("Failed to start {}: ", config.getName(), e);
                return false;
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Get the path to JAR file
     */
    private String getJarPath(String jarFileName) {
        try {
            // Try to load from classpath (WEB-INF/libs inside WAR)
            URL resource = getClass().getClassLoader().getResource("WEB-INF/libs/" + jarFileName);
            if (resource != null) {
                return new File(resource.toURI()).getAbsolutePath();
            }
        } catch (Exception e) {
            logger.warn("Classpath JAR lookup failed for {}: {}", jarFileName, e.getMessage());
        }

        // Fallback: try reading from filesystem (useful for development)
        File fallback = new File("libs/" + jarFileName);
        if (fallback.exists()) {
            return fallback.getAbsolutePath();
        }

        logger.error("Could not locate JAR: {}", jarFileName);
        return null;
    }

    /**
     * Reactively verify that all APIs are responding
     */
    private Mono<Void> verifyApisHealthReactive() {
        logger.info("Verifying API health reactively...");

        return Flux.fromIterable(apiConfigs)
                .flatMap(this::checkApiHealth)
                .doOnNext(result -> {
                    String apiName = (String) result.get("api");
                    String status = (String) result.get("status");
                    if ("UP".equals(status)) {
                        logger.info("{} is healthy ✓", apiName);
                    } else {
                        logger.warn("{} health check failed ✗", apiName);
                    }
                })
                .then();
    }

    /**
     * Check health of a single API reactively
     */
    private Mono<Map<String, Object>> checkApiHealth(ApiConfig config) {
        String healthUrl = "http://localhost:" + config.getPort() + config.getContextPath() + "/health";

        return webClient.get()
                .uri(healthUrl)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(5))
                .map(response -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("api", config.getName());
                    result.put("status", "UP");
                    result.put("url", healthUrl);
                    result.put("response", response);
                    return result;
                })
                .onErrorReturn(Map.of(  // Also ensure this matches the type
                        "api", config.getName(),
                        "status", "DOWN",
                        "url", healthUrl,
                        "error", "Health check failed"
                ));
    }

    /**
     * Get status of all APIs reactively
     */
    public Flux<ApiStatus> getApiStatuses() {
        return Flux.fromIterable(apiConfigs)
                .map(config -> {
                    Process process = runningProcesses.get(config.getName());
                    boolean isRunning = process != null && process.isAlive();

                    return new ApiStatus(
                            config.getName(),
                            config.getPort(),
                            config.getContextPath(),
                            isRunning ? "RUNNING" : "STOPPED",
                            isRunning ? process.pid() : 0
                    );
                });
    }

    /**
     * Perform health check on all APIs reactively
     */
    public Flux<Map<String, Object>> performHealthCheckAll() {
        return Flux.fromIterable(apiConfigs)
                .flatMap(this::checkApiHealth);
    }

    /**
     * Process Mudarabah application reactively by proxying to the main API
     */
    public Mono<Map<String, Object>> processApplicationReactive(
            Mono<FilePart> ektp, Mono<FilePart> menu, Mono<FilePart> bankStatement,
            Mono<FilePart> plan, String googleMapsLink) {

        // Check if main Mudarabah API is running
        String mudarabahApiName = "mudarabah-api";
        Process process = runningProcesses.get(mudarabahApiName);

        if (process == null || !process.isAlive()) {
            return Mono.just(Map.<String, Object>of(  // Explicit type parameters
                    "success", false,
                    "message", "Main Mudarabah API is not running",
                    "timestamp", java.time.Instant.now().toString()
            ));
        }

        // Build multipart request
        return buildMultipartBody(ektp, menu, bankStatement, plan, googleMapsLink)
                .flatMap(multipartBody -> {
                    String mudarabahUrl = "http://localhost:8085/mudarabah/process";

                    return webClient.post()
                            .uri(mudarabahUrl)
                            .contentType(MediaType.MULTIPART_FORM_DATA)
                            .body(multipartBody)
                            .retrieve()
                            .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})  // Use ParameterizedTypeReference
                            .timeout(Duration.ofMinutes(5))
                            .onErrorReturn(Map.<String, Object>of(  // Explicit type parameters
                                    "success", false,
                                    "message", "Failed to process application through main API",
                                    "timestamp", java.time.Instant.now().toString()
                            ));
                });
    }

    /**
     * Build multipart body for file uploads
     */
    private Mono<BodyInserters.MultipartInserter> buildMultipartBody(
            Mono<FilePart> ektp, Mono<FilePart> menu, Mono<FilePart> bankStatement,
            Mono<FilePart> plan, String googleMapsLink) {

        return Mono.fromCallable(() -> {
            MultipartBodyBuilder builder = new MultipartBodyBuilder();

            // Add Google Maps link if provided
            if (googleMapsLink != null && !googleMapsLink.trim().isEmpty()) {
                builder.part("googleMapsLink", googleMapsLink);
            }

            return BodyInserters.fromMultipartData(builder.build());
        }).flatMap(inserter -> {
            // Add file parts
            Mono<BodyInserters.MultipartInserter> result = Mono.just(inserter);

            if (ektp != null) {
                result = result.flatMap(ins -> addFilePart(ins, "ektp", ektp));
            }
            if (menu != null) {
                result = result.flatMap(ins -> addFilePart(ins, "menu", menu));
            }
            if (bankStatement != null) {
                result = result.flatMap(ins -> addFilePart(ins, "bankStatement", bankStatement));
            }
            if (plan != null) {
                result = result.flatMap(ins -> addFilePart(ins, "plan", plan));
            }

            return result;
        });
    }

    /**
     * Add file part to multipart body
     */
    private Mono<BodyInserters.MultipartInserter> addFilePart(
            BodyInserters.MultipartInserter inserter, String name, Mono<FilePart> filePart) {
        return filePart.map(fp -> {
            MultipartBodyBuilder builder = new MultipartBodyBuilder();
            builder.part(name, fp);
            return BodyInserters.fromMultipartData(builder.build());
        });
    }

    /**
     * Start a specific API
     */
    public Mono<Boolean> startSpecificApi(String apiName) {
        return Mono.fromCallable(() -> {
            ApiConfig config = apiConfigs.stream()
                    .filter(c -> c.getName().equals(apiName))
                    .findFirst()
                    .orElse(null);

            if (config == null) {
                logger.error("API not found: {}", apiName);
                return false;
            }

            Process existingProcess = runningProcesses.get(apiName);
            if (existingProcess != null && existingProcess.isAlive()) {
                logger.info("API {} is already running", apiName);
                return true;
            }

            return true; // Will be implemented by startApiReactive
        }).flatMap(found -> {
            if (!found) return Mono.just(false);

            ApiConfig config = apiConfigs.stream()
                    .filter(c -> c.getName().equals(apiName))
                    .findFirst()
                    .orElse(null);

            return startApiReactive(config);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Stop a specific API
     */
    public Mono<Boolean> stopSpecificApi(String apiName) {
        return Mono.fromCallable(() -> {
            Process process = runningProcesses.get(apiName);
            if (process == null) {
                logger.warn("No process found for API: {}", apiName);
                return false;
            }

            try {
                logger.info("Stopping API: {}", apiName);
                process.destroy();

                if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
                    logger.warn("Process did not stop gracefully, forcing termination: {}", apiName);
                    process.destroyForcibly();
                }

                runningProcesses.remove(apiName);
                logger.info("API stopped successfully: {}", apiName);
                return true;

            } catch (Exception e) {
                logger.error("Error stopping API {}: ", apiName, e);
                return false;
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Restart a specific API
     */
    public Mono<Boolean> restartSpecificApi(String apiName) {
        return stopSpecificApi(apiName)
                .delayElement(Duration.ofSeconds(2))
                .flatMap(stopped -> {
                    if (stopped) {
                        return startSpecificApi(apiName);
                    } else {
                        return Mono.just(false);
                    }
                });
    }

    /**
     * Get logs for a specific API
     */
    public Mono<List<String>> getApiLogs(String apiName, int lines) {
        return Mono.fromCallable(() -> {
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
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Stop all APIs when the orchestrator shuts down
     */
    @PreDestroy
    public void stopAllApis() {
        logger.info("Shutting down all APIs...");

        Flux.fromIterable(runningProcesses.entrySet())
                .flatMap(entry ->
                        Mono.fromCallable(() -> {
                            try {
                                String apiName = entry.getKey();
                                Process process = entry.getValue();

                                logger.info("Stopping {} (PID: {})", apiName, process.pid());

                                process.destroy();
                                if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
                                    logger.warn("Process did not stop gracefully, forcing termination: {}", apiName);
                                    process.destroyForcibly();
                                }

                                logger.info("Process stopped successfully: {}", apiName);
                                return true;

                            } catch (Exception e) {
                                logger.error("Error stopping process: ", e);
                                return false;
                            }
                        }).subscribeOn(Schedulers.boundedElastic())
                )
                .blockLast(Duration.ofSeconds(30));

        runningProcesses.clear();
        logger.info("All APIs stopped");
    }

    // Inner classes for configuration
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
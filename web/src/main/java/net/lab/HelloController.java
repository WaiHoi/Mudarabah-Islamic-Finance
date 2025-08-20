package net.lab;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@RestController
public class HelloController {

    // Console capture fields
    private final Queue<LogEntry> logBuffer = new ConcurrentLinkedQueue<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final int MAX_BUFFER_SIZE = 10000;

    private PrintStream originalOut;
    private PrintStream originalErr;
    private boolean capturing = false;
    private long captureStartTime;

    @EventListener(ApplicationStartedEvent.class)
    public void startCapture() {
        captureStartTime = System.currentTimeMillis();

        // Store original streams
        originalOut = System.out;
        originalErr = System.err;

        // Create custom PrintStreams that capture output
        System.setOut(new PrintStream(new TeeOutputStream(originalOut, "STDOUT")));
        System.setErr(new PrintStream(new TeeOutputStream(originalErr, "STDERR")));

        capturing = true;

        // Add a startup log entry
        addLogEntry("=== Console log capture started ===", "SYSTEM");

        System.out.println("✅ Console log capture initialized - logs available at POST /logs");

        // Generate static Swagger documentation
        generateStaticSwaggerDocumentation();
    }

    // Generate static Swagger HTML files
    public void generateStaticSwaggerDocumentation() {
        try {
            // Create docs directory at project root level (go up from web module)
            Path projectRoot = Paths.get("").toAbsolutePath();

            // If we're in a submodule (like 'web'), go up to project root
            if (projectRoot.getFileName().toString().contains("web")) {
                projectRoot = projectRoot.getParent();
            }

            Path docsDir = projectRoot.resolve("docs");
            if (!Files.exists(docsDir)) {
                Files.createDirectories(docsDir);
            }

            System.out.println("📁 Creating docs at: " + docsDir.toAbsolutePath());

            // Generate OpenAPI specification JSON
            String openApiSpec = generateOpenApiSpec();
            Files.write(docsDir.resolve("swagger.json"), openApiSpec.getBytes(StandardCharsets.UTF_8));

            // Generate static HTML
            String swaggerHtml = generateSwaggerHtml();
            Files.write(docsDir.resolve("index.html"), swaggerHtml.getBytes(StandardCharsets.UTF_8));

            // Copy Swagger UI assets (CSS, JS)
            copySwaggerAssets(docsDir);

            System.out.println("✅ Static Swagger documentation generated in /docs folder");

        } catch (Exception e) {
            System.err.println("❌ Failed to generate static Swagger documentation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String generateOpenApiSpec() {
        // Generate your OpenAPI specification
        return """
        {
          "openapi": "3.0.3",
          "info": {
            "title": "Lab API",
            "description": "Console Log Capture API",
            "version": "1.0.0"
          },
          "servers": [
            {
              "url": "http://localhost:8080",
              "description": "Development server"
            }
          ],
          "paths": {
            "/hello": {
              "get": {
                "summary": "Hello World endpoint",
                "responses": {
                  "200": {
                    "description": "Success",
                    "content": {
                      "text/plain": {
                        "schema": {
                          "type": "string",
                          "example": "HELLO WORLD!"
                        }
                      }
                    }
                  }
                }
              }
            },
            "/logs": {
              "get": {
                "summary": "Get console logs",
                "responses": {
                  "200": {
                    "description": "Success",
                    "content": {
                      "application/json": {
                        "schema": {
                          "type": "object",
                          "properties": {
                            "success": {"type": "boolean"},
                            "totalAvailable": {"type": "integer"},
                            "returned": {"type": "integer"},
                            "logs": {
                              "type": "array",
                              "items": {"type": "string"}
                            },
                            "timestamp": {"type": "integer"},
                            "captureStarted": {"type": "integer"}
                          }
                        }
                      }
                    }
                  }
                }
              }
            },
            "/logs/clear": {
              "post": {
                "summary": "Clear console logs",
                "responses": {
                  "200": {
                    "description": "Success",
                    "content": {
                      "application/json": {
                        "schema": {
                          "type": "object",
                          "properties": {
                            "success": {"type": "boolean"},
                            "clearedLogCount": {"type": "integer"},
                            "message": {"type": "string"},
                            "timestamp": {"type": "integer"}
                          }
                        }
                      }
                    }
                  }
                }
              }
            },
            "/logs/status": {
              "get": {
                "summary": "Get log capture status",
                "responses": {
                  "200": {
                    "description": "Success",
                    "content": {
                      "application/json": {
                        "schema": {
                          "type": "object",
                          "properties": {
                            "capturing": {"type": "boolean"},
                            "totalLogs": {"type": "integer"},
                            "captureStarted": {"type": "integer"},
                            "maxBufferSize": {"type": "integer"},
                            "timestamp": {"type": "integer"}
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
        """;
    }

    private String generateSwaggerHtml() {
        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <title>Lab API Documentation</title>
          <link rel="stylesheet" type="text/css" href="https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-bundle.css" />
          <style>
            html {
              box-sizing: border-box;
              overflow: -moz-scrollbars-vertical;
              overflow-y: scroll;
            }
            *, *:before, *:after {
              box-sizing: inherit;
            }
            body {
              margin:0;
              background: #fafafa;
            }
          </style>
        </head>
        <body>
          <div id="swagger-ui"></div>
          <script src="https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-bundle.js"></script>
          <script src="https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-standalone-preset.js"></script>
          <script>
            window.onload = function() {
              // Load the local swagger.json file
              fetch('./swagger.json')
                .then(response => response.json())
                .then(spec => {
                  const ui = SwaggerUIBundle({
                    spec: spec,
                    dom_id: '#swagger-ui',
                    deepLinking: true,
                    presets: [
                      SwaggerUIBundle.presets.apis,
                      SwaggerUIStandalonePreset
                    ],
                    plugins: [
                      SwaggerUIBundle.plugins.DownloadUrl
                    ],
                    layout: "StandaloneLayout"
                  });
                })
                .catch(error => {
                  console.error('Error loading swagger.json:', error);
                  document.getElementById('swagger-ui').innerHTML = 
                    '<h2>Error loading API documentation</h2><p>' + error.message + '</p>';
                });
            }
          </script>
        </body>
        </html>
        """;
    }

    private void copySwaggerAssets(Path docsDir) throws IOException {
        // For this example, we're using CDN links in the HTML
        // If you want to download and include the assets locally, you can implement that here
        System.out.println("Using CDN links for Swagger UI assets");
    }

    // New endpoint to regenerate documentation
    @PostMapping("/docs/regenerate")
    public ResponseEntity<Map<String, Object>> regenerateDocumentation() {
        try {
            generateStaticSwaggerDocumentation();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Static Swagger documentation regenerated successfully");
            response.put("location", "./docs/index.html");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());

            return ResponseEntity.ok(errorResponse);
        }
    }

    // Cleanup method (called manually if needed)
    public void stopCapture() {
        if (capturing) {
            // Restore original streams
            System.setOut(originalOut);
            System.setErr(originalErr);
            capturing = false;

            originalOut.println("Console log capture stopped");
        }
    }

    @GetMapping("/hello")
    public String hello() {
        return "HELLO WORLD!";
    }

    @GetMapping("/logs")
    public ResponseEntity<Map<String, Object>> getLogs() {
        try {
            Map<String, Object> response = new HashMap<>();

            // Return ALL logs without any limit
            List<String> logs = getAllLogsFromBuffer();

            response.put("success", true);
            response.put("totalAvailable", logBuffer.size());
            response.put("returned", logs.size());
            response.put("logs", logs);
            response.put("timestamp", System.currentTimeMillis());
            response.put("captureStarted", captureStartTime);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("logs", Collections.emptyList());

            return ResponseEntity.ok(errorResponse);
        }
    }

    @PostMapping("/logs/clear")
    public ResponseEntity<Map<String, Object>> clearLogs() {
        int clearedCount = clearLogBuffer();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("clearedLogCount", clearedCount);
        response.put("message", "Console logs cleared");
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/status")
    public ResponseEntity<Map<String, Object>> getLogStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("capturing", capturing);
        status.put("totalLogs", logBuffer.size());
        status.put("captureStarted", captureStartTime);
        status.put("maxBufferSize", MAX_BUFFER_SIZE);
        status.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(status);
    }

    // Helper methods
    private List<String> getAllLogsFromBuffer() {
        lock.readLock().lock();
        try {
            return logBuffer.stream()
                    .map(entry -> String.format("[%s] %s", entry.type, entry.message))
                    .collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<String> getLogsFromBuffer(int maxLines, String logType) {
        lock.readLock().lock();
        try {
            return logBuffer.stream()
                    .filter(entry -> "ALL".equals(logType) || logType.equals(entry.type))
                    .map(entry -> String.format("[%s] %s", entry.type, entry.message))
                    .skip(Math.max(0, logBuffer.size() - maxLines))
                    .collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);
        } finally {
            lock.readLock().unlock();
        }
    }

    private int clearLogBuffer() {
        lock.writeLock().lock();
        try {
            int size = logBuffer.size();
            logBuffer.clear();
            addLogEntry("=== Logs cleared ===", "SYSTEM");
            return size;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void addLogEntry(String message, String type) {
        lock.writeLock().lock();
        try {
            logBuffer.offer(new LogEntry(message, type, System.currentTimeMillis()));

            // Keep buffer size under control
            while (logBuffer.size() > MAX_BUFFER_SIZE) {
                logBuffer.poll();
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    // Inner classes
    private class TeeOutputStream extends OutputStream {
        private final OutputStream original;
        private final String type;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        public TeeOutputStream(OutputStream original, String type) {
            this.original = original;
            this.type = type;
        }

        @Override
        public void write(int b) throws IOException {
            original.write(b);
            buffer.write(b);

            // If we hit a newline, capture the line
            if (b == '\n' || b == '\r') {
                String line = buffer.toString().trim();
                if (!line.isEmpty()) {
                    addLogEntry(line, type);
                }
                buffer.reset();
            }
        }

        @Override
        public void flush() throws IOException {
            original.flush();
        }

        @Override
        public void close() throws IOException {
            original.close();
        }
    }

    private static class LogEntry {
        final String message;
        final String type;
        final long timestamp;

        LogEntry(String message, String type, long timestamp) {
            this.message = message;
            this.type = type;
            this.timestamp = timestamp;
        }
    }
}
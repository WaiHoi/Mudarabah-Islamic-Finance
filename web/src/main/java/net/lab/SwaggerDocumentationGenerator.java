package net.lab;

import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;

@Component
public class SwaggerDocumentationGenerator {

    @Value("${server.port:8080}")
    private String serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @EventListener(ApplicationStartedEvent.class)
    public void generateStaticSwaggerDocumentation() {
        // Wait a bit for the application to fully start
        new Thread(() -> {
            try {
                Thread.sleep(3000); // Wait 3 seconds for app to be ready

                // Create docs directory at project root
                Path projectRoot = findProjectRoot();
                Path docsDir = projectRoot.resolve("docs");

                if (!Files.exists(docsDir)) {
                    Files.createDirectories(docsDir);
                }

                System.out.println("📁 Creating Swagger docs at: " + docsDir.toAbsolutePath());

                // Get OpenAPI spec from springdoc endpoint
                String openApiSpec = fetchOpenApiSpec();
                Files.write(docsDir.resolve("swagger.json"), openApiSpec.getBytes(StandardCharsets.UTF_8));

                // Generate static HTML
                String swaggerHtml = generateSwaggerHtml();
                Files.write(docsDir.resolve("index.html"), swaggerHtml.getBytes(StandardCharsets.UTF_8));

                System.out.println("✅ Static Swagger documentation generated successfully!");
                System.out.println("📖 Open: " + docsDir.resolve("index.html").toAbsolutePath());

            } catch (Exception e) {
                System.err.println("❌ Failed to generate static Swagger documentation: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }

    private Path findProjectRoot() {
        Path current = Paths.get("").toAbsolutePath();

        // Look for project root indicators
        while (current != null) {
            // Check if we're in a multi-module project
            if (Files.exists(current.resolve("pom.xml")) ||
                    Files.exists(current.resolve("build.gradle")) ||
                    Files.exists(current.resolve("settings.gradle"))) {

                // If we see multiple module directories, this is likely the root
                long moduleCount = 0;
                try {
                    moduleCount = Files.list(current)
                            .filter(Files::isDirectory)
                            .filter(p -> !p.getFileName().toString().startsWith("."))
                            .count();
                } catch (IOException e) {
                    // ignore
                }

                if (moduleCount > 3) { // Likely multi-module project root
                    return current;
                }
            }
            current = current.getParent();
        }

        // Default to current directory if we can't find project root
        return Paths.get("").toAbsolutePath();
    }

    private String fetchOpenApiSpec() throws IOException {
        String baseUrl = "http://localhost:" + serverPort;
        if (contextPath != null && !contextPath.isEmpty()) {
            baseUrl += contextPath;
        }

        // Try different common springdoc endpoints
        String[] endpoints = {
                baseUrl + "/v3/api-docs",
                baseUrl + "/api-docs",
                baseUrl + "/v3/api-docs.yaml"
        };

        for (String endpoint : endpoints) {
            try {
                System.out.println("🔍 Trying to fetch OpenAPI spec from: " + endpoint);
                URL url = new URL(endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                if (conn.getResponseCode() == 200) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream()))) {
                        StringBuilder response = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line).append("\n");
                        }
                        System.out.println("✅ Successfully fetched OpenAPI spec");
                        return response.toString();
                    }
                }
            } catch (Exception e) {
                System.out.println("⚠️ Failed to fetch from " + endpoint + ": " + e.getMessage());
            }
        }

        // Fallback: return a basic spec
        System.out.println("📝 Using fallback OpenAPI specification");
        return getFallbackOpenApiSpec();
    }

    private String getFallbackOpenApiSpec() {
        return """
        {
          "openapi": "3.0.3",
          "info": {
            "title": "SMU AHOI Service API",
            "description": "Generated API documentation",
            "version": "1.0.0"
          },
          "servers": [
            {
              "url": "http://localhost:""" + serverPort + """",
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
                          "type": "string"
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
          <title>SMU AHOI Service API Documentation</title>
          <link rel="stylesheet" type="text/css" href="https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-bundle.css" />
          <link rel="icon" type="image/png" href="https://unpkg.com/swagger-ui-dist@4.15.5/favicon-32x32.png" sizes="32x32" />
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
            .swagger-ui .topbar {
              display: none;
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
                .then(response => {
                  if (!response.ok) {
                    throw new Error('Failed to load swagger.json: ' + response.statusText);
                  }
                  return response.json();
                })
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
                    layout: "StandaloneLayout",
                    defaultModelsExpandDepth: 1,
                    defaultModelExpandDepth: 1,
                    docExpansion: "none"
                  });
                  
                  console.log('✅ Swagger UI loaded successfully');
                })
                .catch(error => {
                  console.error('❌ Error loading API documentation:', error);
                  document.getElementById('swagger-ui').innerHTML = 
                    '<div style="padding: 20px; text-align: center;">' +
                    '<h2 style="color: #f93e3e;">Error Loading API Documentation</h2>' +
                    '<p>Failed to load swagger.json: ' + error.message + '</p>' +
                    '<p>Please check that the file exists and is valid JSON.</p>' +
                    '</div>';
                });
            }
          </script>
        </body>
        </html>
        """;
    }
}
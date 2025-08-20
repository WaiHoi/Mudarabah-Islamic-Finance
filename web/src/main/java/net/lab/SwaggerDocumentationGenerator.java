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
        return "{\n" +
                "  \"openapi\": \"3.0.3\",\n" +
                "  \"info\": {\n" +
                "    \"title\": \"SMU AHOI Service API\",\n" +
                "    \"description\": \"Generated API documentation\",\n" +
                "    \"version\": \"1.0.0\"\n" +
                "  },\n" +
                "  \"servers\": [\n" +
                "    {\n" +
                "      \"url\": \"http://localhost:" + serverPort + "\",\n" +
                "      \"description\": \"Development server\"\n" +
                "    }\n" +
                "  ],\n" +
                "  \"paths\": {\n" +
                "    \"/hello\": {\n" +
                "      \"get\": {\n" +
                "        \"summary\": \"Hello World endpoint\",\n" +
                "        \"responses\": {\n" +
                "          \"200\": {\n" +
                "            \"description\": \"Success\",\n" +
                "            \"content\": {\n" +
                "              \"text/plain\": {\n" +
                "                \"schema\": {\n" +
                "                  \"type\": \"string\"\n" +
                "                }\n" +
                "              }\n" +
                "            }\n" +
                "          }\n" +
                "        }\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
    }

    private String generateSwaggerHtml() {
        return "<!DOCTYPE html>\n" +
                "<html lang=\"en\">\n" +
                "<head>\n" +
                "  <meta charset=\"UTF-8\">\n" +
                "  <title>SMU AHOI Service API Documentation</title>\n" +
                "  <link rel=\"stylesheet\" type=\"text/css\" href=\"https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-bundle.css\" />\n" +
                "  <link rel=\"icon\" type=\"image/png\" href=\"https://unpkg.com/swagger-ui-dist@4.15.5/favicon-32x32.png\" sizes=\"32x32\" />\n" +
                "  <style>\n" +
                "    html {\n" +
                "      box-sizing: border-box;\n" +
                "      overflow: -moz-scrollbars-vertical;\n" +
                "      overflow-y: scroll;\n" +
                "    }\n" +
                "    *, *:before, *:after {\n" +
                "      box-sizing: inherit;\n" +
                "    }\n" +
                "    body {\n" +
                "      margin:0;\n" +
                "      background: #fafafa;\n" +
                "    }\n" +
                "    .swagger-ui .topbar {\n" +
                "      display: none;\n" +
                "    }\n" +
                "  </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "  <div id=\"swagger-ui\"></div>\n" +
                "  <script src=\"https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-bundle.js\"></script>\n" +
                "  <script src=\"https://unpkg.com/swagger-ui-dist@4.15.5/swagger-ui-standalone-preset.js\"></script>\n" +
                "  <script>\n" +
                "    window.onload = function() {\n" +
                "      // Load the local swagger.json file\n" +
                "      fetch('./swagger.json')\n" +
                "        .then(response => {\n" +
                "          if (!response.ok) {\n" +
                "            throw new Error('Failed to load swagger.json: ' + response.statusText);\n" +
                "          }\n" +
                "          return response.json();\n" +
                "        })\n" +
                "        .then(spec => {\n" +
                "          const ui = SwaggerUIBundle({\n" +
                "            spec: spec,\n" +
                "            dom_id: '#swagger-ui',\n" +
                "            deepLinking: true,\n" +
                "            presets: [\n" +
                "              SwaggerUIBundle.presets.apis,\n" +
                "              SwaggerUIStandalonePreset\n" +
                "            ],\n" +
                "            plugins: [\n" +
                "              SwaggerUIBundle.plugins.DownloadUrl\n" +
                "            ],\n" +
                "            layout: \"StandaloneLayout\",\n" +
                "            defaultModelsExpandDepth: 1,\n" +
                "            defaultModelExpandDepth: 1,\n" +
                "            docExpansion: \"none\"\n" +
                "          });\n" +
                "          \n" +
                "          console.log('✅ Swagger UI loaded successfully');\n" +
                "        })\n" +
                "        .catch(error => {\n" +
                "          console.error('❌ Error loading API documentation:', error);\n" +
                "          document.getElementById('swagger-ui').innerHTML = \n" +
                "            '<div style=\"padding: 20px; text-align: center;\">' +\n" +
                "            '<h2 style=\"color: #f93e3e;\">Error Loading API Documentation</h2>' +\n" +
                "            '<p>Failed to load swagger.json: ' + error.message + '</p>' +\n" +
                "            '<p>Please check that the file exists and is valid JSON.</p>' +\n" +
                "            '</div>';\n" +
                "        });\n" +
                "    }\n" +
                "  </script>\n" +
                "</body>\n" +
                "</html>";
    }
}
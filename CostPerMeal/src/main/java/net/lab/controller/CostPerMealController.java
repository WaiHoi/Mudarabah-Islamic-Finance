package net.lab.controller;

import net.lab.dto.ProductResult;
import net.lab.service.CostPerMealService;
import net.lab.service.FileWriterService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cost Per Meal Controller - App Relative Storage
 */
@RestController
@RequestMapping("/CostPerMeal")
@CrossOrigin(origins = "*")
public class CostPerMealController {

    private final CostPerMealService costPerMealService;
    private final FileWriterService fileWriterService;

    @Value("${costpermeal.input.file:ingredients.txt}")
    private String inputFile;

    @Value("${costpermeal.output.file:cost_results.txt}")
    private String outputFile;

    @Value("${costpermeal.storage.directory:data/results/}")
    private String storageDirectory;

    public CostPerMealController(CostPerMealService costPerMealService,
                                 FileWriterService fileWriterService) {
        this.costPerMealService = costPerMealService;
        this.fileWriterService = fileWriterService;
    }

    /**
     * Process ingredients file and save to app-relative storage
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> processIngredientsFile() {

        try {
            List<ProductResult> results = costPerMealService.processIngredientsFile(inputFile, outputFile);

            // Calculate statistics
            long foundCount = results.stream().mapToLong(r -> r.isFound() ? 1 : 0).sum();
            long totalCost = results.stream().mapToLong(r -> r.isFound() ? r.getPrice() : 0).sum();

            String appFilePath = fileWriterService.getOutputFilePath(outputFile);
            File outputFileObj = fileWriterService.getOutputFile(outputFile);
            Path absolutePath = outputFileObj.toPath().toAbsolutePath();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("totalProducts", results.size());
            response.put("foundProducts", foundCount);
            response.put("notFoundProducts", results.size() - foundCount);
            response.put("totalEstimatedCost", totalCost);
            response.put("inputFile", inputFile);
            response.put("outputFile", appFilePath);
            response.put("absolutePath", absolutePath.toString());
            response.put("storageDirectory", storageDirectory);
            response.put("storageType", "APP_RELATIVE");
            response.put("message", "✅ Results saved to app storage at: " + appFilePath);
            response.put("note", "📁 File persists within application directory structure");
            response.put("results", results);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("inputFile", inputFile);
            errorResponse.put("storageDirectory", storageDirectory);
            errorResponse.put("outputFile", fileWriterService.getOutputFilePath(outputFile));
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Path currentPath = Paths.get("").toAbsolutePath();

        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Cost Per Meal API",
                "version", "1.0.0",
                "inputFile", inputFile,
                "outputFile", fileWriterService.getOutputFilePath(outputFile),
                "storageDirectory", storageDirectory,
                "storageType", "APP_RELATIVE",
                "workingDirectory", currentPath.toString()
        ));
    }

    /**
     * Download the generated results file from app storage
     */
    @GetMapping("/download")
    public ResponseEntity<String> downloadResultsFile() {
        try {
            File file = fileWriterService.getOutputFile(outputFile);
            if (file.exists()) {
                String content = java.nio.file.Files.readString(file.toPath());
                return ResponseEntity.ok()
                        .header("Content-Disposition", "attachment; filename=\"" + outputFile + "\"")
                        .header("Content-Type", "text/csv")
                        .header("X-File-Location", file.getAbsolutePath())
                        .header("X-Storage-Type", "APP_RELATIVE")
                        .body(content);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Check if results file exists in app storage
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> checkFileStatus() {
        File file = fileWriterService.getOutputFile(outputFile);
        Path currentPath = Paths.get("").toAbsolutePath();

        Map<String, Object> status = new HashMap<>();
        status.put("fileExists", file.exists());
        status.put("appFilePath", fileWriterService.getOutputFilePath(outputFile));
        status.put("absolutePath", file.getAbsolutePath());
        status.put("storageDirectory", storageDirectory);
        status.put("workingDirectory", currentPath.toString());
        status.put("storageType", "APP_RELATIVE");

        if (file.exists()) {
            status.put("fileSize", file.length());
            status.put("lastModified", file.lastModified());
            status.put("message", "✅ App storage file exists and ready for use");
        } else {
            status.put("message", "❌ No file found in app storage. Run /analyze to generate one.");
        }

        return ResponseEntity.ok(status);
    }

    /**
     * Get storage info and directory structure
     */
    @GetMapping("/storage-info")
    public ResponseEntity<Map<String, Object>> getStorageInfo() {
        Path currentPath = Paths.get("").toAbsolutePath();
        File storageDir = new File(storageDirectory);

        Map<String, Object> info = new HashMap<>();
        info.put("workingDirectory", currentPath.toString());
        info.put("storageDirectory", storageDirectory);
        info.put("storageDirectoryExists", storageDir.exists());
        info.put("storageAbsolutePath", storageDir.getAbsolutePath());
        info.put("storageType", "APP_RELATIVE");
        info.put("description", "Files are saved relative to the app's working directory");

        // List files in storage directory if it exists
        if (storageDir.exists() && storageDir.isDirectory()) {
            File[] files = storageDir.listFiles();
            if (files != null) {
                java.util.List<String> fileList = new java.util.ArrayList<>();
                for (File f : files) {
                    fileList.add(f.getName() + " (" + f.length() + " bytes)");
                }
                info.put("existingFiles", fileList);
            }
        }

        return ResponseEntity.ok(info);
    }
}
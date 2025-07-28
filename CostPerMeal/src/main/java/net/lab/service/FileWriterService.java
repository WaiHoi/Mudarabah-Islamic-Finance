package net.lab.service;

import net.lab.dto.ProductResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service to write results using relative paths within the application
 */
@Service
public class FileWriterService {

    private static final Logger logger = LoggerFactory.getLogger(FileWriterService.class);

    @Value("${costpermeal.storage.directory:data/results/}")
    private String storageDirectory;

    /**
     * Write product results to app-relative storage directory
     */
    public void writeResultsToFile(List<ProductResult> results, String filename) {

        // Create storage directory structure within the app
        File outputDir = new File(storageDirectory);
        if (!outputDir.exists()) {
            boolean created = outputDir.mkdirs();
            logger.info("📂 Created app storage directory: {} - Success: {}", storageDirectory, created);
        }

        // Use relative path within app
        String outputPath = storageDirectory + filename;
        File outputFile = new File(outputPath);

        // Get paths for logging
        Path currentPath = Paths.get("").toAbsolutePath();
        Path absoluteOutputPath = outputFile.toPath().toAbsolutePath();

        logger.info("🏠 App working directory: {}", currentPath);
        logger.info("📁 Storage directory: {}", storageDirectory);
        logger.info("📝 Writing file to: {}", absoluteOutputPath);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputFile))) {

            // Write header with metadata
            writer.write("# Cost Per Meal Results - APP STORAGE");
            writer.newLine();
            writer.write("# Generated: " + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            writer.newLine();
            writer.write("# App Storage Path: " + outputPath);
            writer.newLine();
            writer.write("# Absolute Path: " + absoluteOutputPath);
            writer.newLine();
            writer.write("# Working Directory: " + currentPath);
            writer.newLine();
            writer.write("# Format: ProductName,TokopediaName,PriceText,PriceNumber,URL");
            writer.newLine();

            // Write summary statistics
            long foundCount = results.stream().mapToLong(r -> r.isFound() ? 1 : 0).sum();
            long totalCost = results.stream().mapToLong(r -> r.isFound() ? r.getPrice() : 0).sum();

            writer.write("# Summary: " + foundCount + "/" + results.size() + " products found");
            writer.newLine();
            writer.write("# Total Estimated Cost: " + totalCost);
            writer.newLine();
            writer.write("# Storage Type: App-Relative (Portable)");
            writer.newLine();
            writer.newLine();

            // Write column headers
            writer.write("ProductName,TokopediaName,PriceText,PriceNumber,URL");
            writer.newLine();

            // Write results
            for (ProductResult result : results) {
                if (result.isFound()) {
                    writer.write(String.format("%s,%s,%s,%d,%s",
                            escapeCommas(result.getProductName()),
                            escapeCommas(result.getTokopediaName()),
                            escapeCommas(result.getPriceText()),
                            result.getPrice(),
                            result.getUrl()));
                } else {
                    writer.write(String.format("%s,%s,NOT_FOUND,0,N/A",
                            escapeCommas(result.getProductName()),
                            escapeCommas(result.getTokopediaName())));
                }
                writer.newLine();
            }

            // Flush to ensure data is written
            writer.flush();

            logger.info("✅ Successfully wrote {} results to app storage", results.size());
            logger.info("📊 File size: {} bytes", outputFile.length());
            logger.info("📈 Products found: {}/{}", foundCount, results.size());
            logger.info("💰 Total cost: {}", totalCost);
            logger.info("🏠 File saved at: {}", outputPath);
            logger.info("📍 Absolute location: {}", absoluteOutputPath);

        } catch (IOException e) {
            logger.error("❌ Error writing to app storage: {}", outputPath, e);
            throw new RuntimeException("Failed to write results to app storage: " + outputPath, e);
        }
    }

    /**
     * Get the full path to the output file
     */
    public String getOutputFilePath(String filename) {
        return storageDirectory + filename;
    }

    /**
     * Check if output file exists
     */
    public boolean fileExists(String filename) {
        File file = new File(storageDirectory + filename);
        return file.exists();
    }

    /**
     * Get file info for a given filename
     */
    public File getOutputFile(String filename) {
        return new File(storageDirectory + filename);
    }

    /**
     * Escape commas in CSV fields by wrapping in quotes
     */
    private String escapeCommas(String value) {
        if (value != null && value.contains(",")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
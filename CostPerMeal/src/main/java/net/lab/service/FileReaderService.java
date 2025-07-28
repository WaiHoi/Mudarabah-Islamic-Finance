package net.lab.service;

import net.lab.dto.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Service to read products from text file
 */
@Service
public class FileReaderService {

    private static final Logger logger = LoggerFactory.getLogger(FileReaderService.class);

    /**
     * Read products from ingredients.txt file
     * Expected format: productName, tokopediaName;
     */
    public List<Product> readProductsFromFile(String filename) {
        List<Product> products = new ArrayList<>();

        try {
            ClassPathResource resource = new ClassPathResource(filename);

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream()))) {

                String line;
                int lineNumber = 0;

                while ((line = reader.readLine()) != null) {
                    lineNumber++;

                    // Skip empty lines
                    if (line.trim().isEmpty()) {
                        continue;
                    }

                    try {
                        Product product = parseProductLine(line);
                        if (product != null) {
                            products.add(product);
                            logger.info("Parsed product: {}", product);
                        }
                    } catch (Exception e) {
                        logger.error("Error parsing line {}: {}", lineNumber, line, e);
                    }
                }

                logger.info("Successfully read {} products from {}", products.size(), filename);

            }
        } catch (IOException e) {
            logger.error("Error reading file: {}", filename, e);
        }

        return products;
    }

    /**
     * Parse a single line to extract product information
     * Expected format: "productName, tokopediaName;" or "productName, tokopediaName"
     */
    private Product parseProductLine(String line) {
        // Remove semicolon if present
        line = line.replaceAll(";\\s*$", "").trim();

        // Split by comma
        String[] parts = line.split(",", 2);

        if (parts.length >= 2) {
            String productName = parts[0].trim();
            String tokopediaName = parts[1].trim();

            if (!productName.isEmpty() && !tokopediaName.isEmpty()) {
                return new Product(productName, tokopediaName);
            }
        }

        logger.warn("Invalid line format: {}", line);
        return null;
    }
}
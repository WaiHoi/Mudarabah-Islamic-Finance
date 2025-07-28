package net.lab.service;

import net.lab.dto.Product;
import net.lab.dto.ProductResult;
import net.lab.dto.TokopediaProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Main service that orchestrates the entire process with app-relative storage
 */
@Service
public class CostPerMealService {

    private static final Logger logger = LoggerFactory.getLogger(CostPerMealService.class);

    private final FileReaderService fileReaderService;
    private final TokopediaApiService tokopediaApiService;
    private final FileWriterService fileWriterService;

    public CostPerMealService(FileReaderService fileReaderService,
                              TokopediaApiService tokopediaApiService,
                              FileWriterService fileWriterService) {
        this.fileReaderService = fileReaderService;
        this.tokopediaApiService = tokopediaApiService;
        this.fileWriterService = fileWriterService;
    }

    /**
     * Process ingredients file and generate cost report in app storage
     * @param inputFilename - input file to read from resources
     * @param outputFilename - output file to write to app storage
     * @return List of ProductResult
     */
    public List<ProductResult> processIngredientsFile(String inputFilename, String outputFilename) {
        logger.info("🚀 Starting cost per meal processing...");

        // Step 1: Read products from file
        List<Product> products = fileReaderService.readProductsFromFile(inputFilename);
        if (products.isEmpty()) {
            logger.warn("⚠️ No products found in file: {}", inputFilename);
            return new ArrayList<>();
        }

        logger.info("📖 Found {} products to process", products.size());

        // Step 2: Search each product on Tokopedia
        List<ProductResult> results = new ArrayList<>();

        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            logger.info("🔍 Processing ({}/{}): {}", i + 1, products.size(), product.getProductName());

            ProductResult result = new ProductResult(product.getProductName(), product.getTokopediaName());

            // Search on Tokopedia
            TokopediaProduct tokopediaProduct = tokopediaApiService.searchProduct(product.getTokopediaName());

            if (tokopediaProduct != null) {
                // Found product - extract details
                result.setFound(true);
                result.setPrice(tokopediaProduct.getPrice().getNumber());
                result.setPriceText(tokopediaProduct.getPrice().getText());
                result.setUrl(tokopediaProduct.getUrl());

                logger.info("✅ Found: {} - {}", product.getProductName(), tokopediaProduct.getPrice().getText());
            } else {
                logger.warn("❌ Not found: {}", product.getProductName());
            }

            results.add(result);

            // Add small delay to avoid overwhelming the API
            try {
                Thread.sleep(1000); // 1 second delay
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("⚠️ Processing interrupted");
                break;
            }
        }

        // Step 3: Write results to app storage
        logger.info("💾 Saving results to app storage...");
        fileWriterService.writeResultsToFile(results, outputFilename);

        // Log final statistics
        long foundCount = results.stream().mapToLong(r -> r.isFound() ? 1 : 0).sum();
        long totalCost = results.stream().mapToLong(r -> r.isFound() ? r.getPrice() : 0).sum();

        logger.info("🎉 Processing completed successfully!");
        logger.info("📊 Results: Found {}/{} products", foundCount, results.size());
        logger.info("💰 Total estimated cost: {} IDR", totalCost);
        logger.info("📁 File saved to: {}", fileWriterService.getOutputFilePath(outputFilename));

        return results;
    }
}
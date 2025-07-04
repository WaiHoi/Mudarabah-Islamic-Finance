package net.lab.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

@Service
public class OcrService {

    private static final Logger logger = LoggerFactory.getLogger(OcrService.class);

    // Constants
    private static final String CONTENT_TYPE_IMAGE_PREFIX = "image/";
    private static final String CONTENT_TYPE_PDF = "application/pdf";
    private static final String IMAGE_FORMAT_PNG = "png";
    private static final float PDF_RENDER_DPI = 300.0f;
    private static final int INITIAL_BYTE_ARRAY_SIZE = 1024;

    // Thread pool for PDF page processing
    private final ExecutorService pdfProcessingExecutor = Executors.newFixedThreadPool(8);

    /**
     * Prepares the file content for Gemini API processing with parallel processing support.
     * For images, returns a list containing the single image's bytes.
     * For PDFs, renders each page to a PNG image in parallel and returns a list of these image bytes.
     *
     * @param file The uploaded MultipartFile.
     * @return A list of byte arrays, where each byte array represents an image (a page for PDF).
     * @throws IOException If there's an error reading the file or processing the PDF.
     * @throws IllegalArgumentException If the file type is unsupported.
     */
    public List<byte[]> prepareFileForGeminiParallel(MultipartFile file) throws IOException {
        validateFile(file);

        String contentType = file.getContentType();
        logger.debug("Processing file: {} with content type: {}", file.getOriginalFilename(), contentType);

        if (contentType.startsWith(CONTENT_TYPE_IMAGE_PREFIX)) {
            return processImageFile(file);
        } else if (CONTENT_TYPE_PDF.equalsIgnoreCase(contentType)) {
            return processPdfFileParallel(file);
        } else {
            throw new IllegalArgumentException(
                    String.format("Unsupported file type: %s. Only images (JPG, PNG, GIF, BMP) and PDFs are supported.",
                            contentType));
        }
    }

    /**
     * Legacy method for backward compatibility
     */
    public List<byte[]> prepareFileForGemini(MultipartFile file) throws IOException {
        return prepareFileForGeminiParallel(file);
    }

    private void validateFile(MultipartFile file) {
        if (file == null) {
            throw new IllegalArgumentException("File cannot be null");
        }

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            throw new IllegalArgumentException("Could not determine file type.");
        }
    }

    private List<byte[]> processImageFile(MultipartFile file) throws IOException {
        try {
            byte[] imageBytes = file.getBytes();
            logger.debug("Processed image file: {} ({} bytes)", file.getOriginalFilename(), imageBytes.length);
            return List.of(imageBytes);
        } catch (IOException e) {
            logger.error("Error reading image file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new IOException("Failed to read image file: " + file.getOriginalFilename(), e);
        }
    }

    private List<byte[]> processPdfFileParallel(MultipartFile file) throws IOException {
        try (InputStream pdfInputStream = file.getInputStream()) {
            return convertPdfToImagesParallel(pdfInputStream, file.getOriginalFilename());
        } catch (IOException e) {
            logger.error("Error processing PDF file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new IOException("Failed to process PDF file: " + file.getOriginalFilename(), e);
        }
    }

    private List<byte[]> convertPdfToImagesParallel(InputStream pdfInputStream, String filename) throws IOException {
        try (PDDocument document = PDDocument.load(pdfInputStream)) {
            int pageCount = document.getNumberOfPages();
            logger.debug("Converting PDF {} to images ({} pages) using parallel processing", filename, pageCount);

            PDFRenderer pdfRenderer = new PDFRenderer(document);

            // Create a list to hold CompletableFutures for each page
            List<CompletableFuture<IndexedPageResult>> pageTasks = new ArrayList<>();

            // Process each page in parallel
            for (int page = 0; page < pageCount; page++) {
                final int pageIndex = page;
                CompletableFuture<IndexedPageResult> pageTask = CompletableFuture.supplyAsync(() -> {
                    try {
                        BufferedImage image = pdfRenderer.renderImageWithDPI(pageIndex, PDF_RENDER_DPI);
                        byte[] imageBytes = convertImageToByteArray(image, pageIndex, filename);

                        logger.debug("Converted page {} of {} to image ({} bytes)",
                                pageIndex + 1, filename, imageBytes.length);

                        return new IndexedPageResult(pageIndex, imageBytes);
                    } catch (IOException e) {
                        logger.error("Error converting page {} of PDF {}: {}", pageIndex + 1, filename, e.getMessage());
                        throw new RuntimeException(String.format("Failed to convert page %d of PDF %s", pageIndex + 1, filename), e);
                    }
                }, pdfProcessingExecutor);

                pageTasks.add(pageTask);
            }

            // Wait for all pages to complete and collect results
            List<IndexedPageResult> results = pageTasks.stream()
                    .map(CompletableFuture::join)
                    .sorted((r1, r2) -> Integer.compare(r1.pageIndex, r2.pageIndex)) // Ensure correct order
                    .toList();

            // Extract just the byte arrays in the correct order
            List<byte[]> imageBytesList = results.stream()
                    .map(result -> result.imageBytes)
                    .toList();

            logger.info("Successfully converted PDF {} to {} images using parallel processing", filename, imageBytesList.size());
            return imageBytesList;

        } catch (IOException e) {
            logger.error("Error loading PDF document {}: {}", filename, e.getMessage());
            throw new IOException("Failed to load PDF document: " + filename, e);
        }
    }

    private byte[] convertImageToByteArray(BufferedImage image, int pageNumber, String filename) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(INITIAL_BYTE_ARRAY_SIZE)) {
            boolean written = ImageIO.write(image, IMAGE_FORMAT_PNG, baos);
            if (!written) {
                throw new IOException(String.format("Failed to write image for page %d of %s", pageNumber + 1, filename));
            }
            return baos.toByteArray();
        }
    }

    /**
     * Helper class to maintain page order when processing in parallel
     */
    private static class IndexedPageResult {
        final int pageIndex;
        final byte[] imageBytes;

        IndexedPageResult(int pageIndex, byte[] imageBytes) {
            this.pageIndex = pageIndex;
            this.imageBytes = imageBytes;
        }
    }

    /**
     * Optional: Batch processing for multiple small images
     * This can be useful if you have many small images that can be processed together
     */
    public List<List<byte[]>> batchImages(List<byte[]> images, int batchSize) {
        List<List<byte[]>> batches = new ArrayList<>();
        for (int i = 0; i < images.size(); i += batchSize) {
            int end = Math.min(i + batchSize, images.size());
            batches.add(new ArrayList<>(images.subList(i, end)));
        }
        return batches;
    }
}
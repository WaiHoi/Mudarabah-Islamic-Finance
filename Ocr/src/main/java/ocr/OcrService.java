package ocr;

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

// Service for processing files and preparing them for OCR analysis
@Service
public class OcrService {

    private static final Logger logger = LoggerFactory.getLogger(OcrService.class);
    private static final String CONTENT_TYPE_IMAGE_PREFIX = "image/";
    private static final String CONTENT_TYPE_PDF = "application/pdf";
    private static final String IMAGE_FORMAT_PNG = "png";
    private static final float PDF_RENDER_DPI = 300.0f;

    // Prepare file content for Gemini API processing
    public List<byte[]> prepareFileForGemini(MultipartFile file) throws IOException {
        validateFile(file);

        String contentType = file.getContentType();
        logger.debug("Processing file: {} with content type: {}", file.getOriginalFilename(), contentType);

        if (contentType.startsWith(CONTENT_TYPE_IMAGE_PREFIX)) {
            return processImageFile(file);
        } else if (CONTENT_TYPE_PDF.equalsIgnoreCase(contentType)) {
            return processPdfFile(file);
        } else {
            throw new IllegalArgumentException(
                    String.format("Unsupported file type: %s. Only images and PDFs are supported.", contentType));
        }
    }

    // Validate uploaded file for basic requirements
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be null or empty");
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            throw new IllegalArgumentException("Could not determine file type.");
        }
    }

    // Process image file by reading its bytes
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

    // Process PDF file by converting each page to image
    private List<byte[]> processPdfFile(MultipartFile file) throws IOException {
        try (InputStream pdfInputStream = file.getInputStream()) {
            return convertPdfToImages(pdfInputStream, file.getOriginalFilename());
        } catch (IOException e) {
            logger.error("Error processing PDF file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new IOException("Failed to process PDF file: " + file.getOriginalFilename(), e);
        }
    }

    // Convert PDF pages to PNG images using PDFBox
    private List<byte[]> convertPdfToImages(InputStream pdfInputStream, String filename) throws IOException {
        try (PDDocument document = PDDocument.load(pdfInputStream)) {
            int pageCount = document.getNumberOfPages();
            logger.debug("Converting PDF {} to images ({} pages)", filename, pageCount);

            PDFRenderer pdfRenderer = new PDFRenderer(document);
            List<byte[]> imageBytesList = new ArrayList<>();

            for (int page = 0; page < pageCount; page++) {
                BufferedImage image = pdfRenderer.renderImageWithDPI(page, PDF_RENDER_DPI);
                byte[] imageBytes = convertImageToByteArray(image, page, filename);
                imageBytesList.add(imageBytes);

                logger.debug("Converted page {} of {} to image ({} bytes)",
                        page + 1, filename, imageBytes.length);
            }

            logger.info("Successfully converted PDF {} to {} images", filename, imageBytesList.size());
            return imageBytesList;

        } catch (IOException e) {
            logger.error("Error loading PDF document {}: {}", filename, e.getMessage());
            throw new IOException("Failed to load PDF document: " + filename, e);
        }
    }

    // Convert BufferedImage to byte array in PNG format
    private byte[] convertImageToByteArray(BufferedImage image, int pageNumber, String filename) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            boolean written = ImageIO.write(image, IMAGE_FORMAT_PNG, baos);
            if (!written) {
                throw new IOException(String.format("Failed to write image for page %d of %s", pageNumber + 1, filename));
            }
            return baos.toByteArray();
        }
    }
}
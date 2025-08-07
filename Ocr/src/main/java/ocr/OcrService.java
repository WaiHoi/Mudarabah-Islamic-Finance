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

/**
 * Service for processing files and preparing them for OCR analysis.
 * Handles conversion of PDFs to images and validation of file types.
 */
@Service
public class OcrService {

    private static final Logger logger = LoggerFactory.getLogger(OcrService.class);
    private static final String CONTENT_TYPE_IMAGE_PREFIX = "image/";
    private static final String CONTENT_TYPE_PDF = "application/pdf";
    private static final String IMAGE_FORMAT_PNG = "png";
    private static final float PDF_RENDER_DPI = 300.0f;

    /**
     * Prepares file content for Gemini API processing.
     * For images, returns a list containing the single image's bytes.
     * For PDFs, renders each page to a PNG image and returns a list of these image bytes.
     *
     * @param file The multipart file to process. Must be an image or PDF.
     * @return List of byte arrays representing image data ready for API processing.
     * @throws IOException If there's an error reading the file or converting PDF pages.
     * @throws IllegalArgumentException If the file is null, empty, or has unsupported content type.
     */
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

    /**
     * Validates the uploaded file for basic requirements.
     *
     * @param file The file to validate.
     * @throws IllegalArgumentException If the file is invalid.
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be null or empty");
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            throw new IllegalArgumentException("Could not determine file type.");
        }
    }

    /**
     * Processes an image file by reading its bytes.
     *
     * @param file The image file to process.
     * @return List containing the single image's byte array.
     * @throws IOException If there's an error reading the image file.
     */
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

    /**
     * Processes a PDF file by converting each page to an image.
     *
     * @param file The PDF file to process.
     * @return List of byte arrays, each representing a page rendered as a PNG image.
     * @throws IOException If there's an error processing the PDF file.
     */
    private List<byte[]> processPdfFile(MultipartFile file) throws IOException {
        try (InputStream pdfInputStream = file.getInputStream()) {
            return convertPdfToImages(pdfInputStream, file.getOriginalFilename());
        } catch (IOException e) {
            logger.error("Error processing PDF file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new IOException("Failed to process PDF file: " + file.getOriginalFilename(), e);
        }
    }

    /**
     * Converts PDF pages to PNG images using PDFBox.
     *
     * @param pdfInputStream Input stream containing the PDF data.
     * @param filename Original filename for logging purposes.
     * @return List of byte arrays, each representing a page rendered as a PNG image.
     * @throws IOException If there's an error loading the PDF document or rendering pages.
     */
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

    /**
     * Converts a BufferedImage to a byte array in PNG format.
     *
     * @param image The BufferedImage to convert.
     * @param pageNumber Page number for logging purposes (0-based).
     * @param filename Original filename for logging purposes.
     * @return Byte array containing the PNG image data.
     * @throws IOException If there's an error writing the image to bytes.
     */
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
package ocr;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Utility class for HTTP-related operations.
 * Provides common functionality for processing HTTP responses.
 */
public class HttpUtils {

    /**
     * Reads the entire content from an InputStream into a String.
     * Uses UTF-8 encoding and automatically closes the stream when done.
     *
     * @param inputStream The InputStream to read from (e.g., connection.getInputStream() or connection.getErrorStream()).
     *                   Can be null, in which case an empty string is returned.
     * @return The content of the InputStream as a String, or empty string if inputStream is null.
     * @throws IOException If an I/O error occurs while reading the stream.
     */
    public static String readResponse(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }
}
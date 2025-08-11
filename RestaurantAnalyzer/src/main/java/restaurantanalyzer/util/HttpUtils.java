package restaurantanalyzer.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Utility class for HTTP operations and request handling.
 * Provides standardized methods for making HTTP requests and reading responses.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
public class HttpUtils {

    /**
     * Logger for HTTP operations.
     */
    private static final Logger logger = LoggerFactory.getLogger(HttpUtils.class);

    /**
     * User agent string for HTTP requests.
     */
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; Restaurant-Analyzer/1.0)";

    /**
     * Connection timeout in milliseconds.
     */
    private static final int CONNECT_TIMEOUT = 15000;

    /**
     * Read timeout in milliseconds.
     */
    private static final int READ_TIMEOUT = 15000;

    /**
     * Makes an HTTP GET request to the specified URL.
     * Includes proper timeout settings and user agent header.
     *
     * @param requestUrl The URL to make the request to
     * @return The response body as a string, or null if the request fails
     */
    public static String makeHttpRequest(String requestUrl) {
        try {
            URL url = new URL(requestUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setRequestProperty("User-Agent", USER_AGENT);

            int responseCode = connection.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                return readResponse(connection.getInputStream());
            } else {
                logger.warn("HTTP request failed with response code: {}", responseCode);
                String errorResponse = readResponse(connection.getErrorStream());
                logger.debug("Error response: {}", errorResponse);
                return null;
            }
        } catch (Exception e) {
            logger.error("Error making HTTP request to {}: {}", requestUrl, e.getMessage());
            return null;
        }
    }

    /**
     * Reads the response from an InputStream and returns it as a string.
     * Uses UTF-8 encoding and properly closes the stream.
     *
     * @param inputStream The InputStream to read from
     * @return The response content as a string, or null if reading fails
     */
    public static String readResponse(InputStream inputStream) {
        if (inputStream == null) return null;

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        } catch (Exception e) {
            logger.error("Error reading response: {}", e.getMessage());
        }
        return response.toString();
    }
}
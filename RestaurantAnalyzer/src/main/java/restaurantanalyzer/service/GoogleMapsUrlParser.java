package restaurantanalyzer.service;

import restaurantanalyzer.ApiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for parsing Google Maps URLs to extract place identifiers.
 * Handles various Google Maps URL formats including shortened URLs,
 * direct place IDs, coordinate-based URLs, and place name URLs.
 *
 * @author Restaurant Analyzer Team
 * @version 1.0
 * @since 1.0
 */
@Service
public class GoogleMapsUrlParser {

    /**
     * Logger for tracking URL parsing operations.
     */
    private static final Logger logger = LoggerFactory.getLogger(GoogleMapsUrlParser.class);

    /**
     * Extracts a place ID from various Google Maps URL formats.
     * Attempts multiple parsing strategies including direct place IDs,
     * shortened URL expansion, data parameter extraction, and coordinate parsing.
     *
     * @param googleMapsUrl The Google Maps URL to parse
     * @return A place ID string, coordinates string (format: "COORDINATES:lat,lng"), or null if extraction fails
     */
    public String extractPlaceId(String googleMapsUrl) {
        try {
            if (googleMapsUrl == null || googleMapsUrl.trim().isEmpty()) {
                logger.error("URL is null or empty");
                return null;
            }

            String cleanUrl = googleMapsUrl.trim();
            logger.info("🔍 Extracting place ID from URL: {}", cleanUrl);

            // Method 1: Direct place_id parameter
            String placeId = extractDirectPlaceId(cleanUrl);
            if (placeId != null) {
                logger.info("✅ Found direct place_id: {}", placeId);
                return placeId;
            }

            // Method 2: Shortened URL - follow redirects FIRST
            if (cleanUrl.contains("maps.app.goo.gl") || cleanUrl.contains("goo.gl") || cleanUrl.contains("g.co")) {
                String expandedUrl = followRedirects(cleanUrl);
                if (expandedUrl != null && !expandedUrl.equals(cleanUrl)) {
                    logger.info("🔄 Expanded URL: {}", expandedUrl);
                    cleanUrl = expandedUrl;

                    // Try direct place_id on expanded URL
                    placeId = extractDirectPlaceId(expandedUrl);
                    if (placeId != null) {
                        logger.info("✅ Found place_id from expanded URL: {}", placeId);
                        return placeId;
                    }
                }
            }

            // Method 3: Extract from data= parameter (MOST COMMON)
            placeId = extractFromDataParameter(cleanUrl);
            if (placeId != null) {
                logger.info("✅ Found place_id from data parameter: {}", placeId);
                return placeId;
            }

            // Method 4: Extract from @coordinates format
            placeId = extractFromCoordinatesFormat(cleanUrl);
            if (placeId != null) {
                logger.info("✅ Found place_id from coordinates format: {}", placeId);
                return placeId;
            }

            // Method 5: Extract from /place/ URLs with place names (FALLBACK)
            placeId = extractFromPlaceUrl(cleanUrl);
            if (placeId != null) {
                logger.info("✅ Extracted place_id from place URL: {}", placeId);
                return placeId;
            }

            logger.error("❌ Could not extract valid place_id from URL: {}", cleanUrl);
            return null;

        } catch (Exception e) {
            logger.error("💥 Error parsing Google Maps URL: {}", e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Extracts place ID directly from URL parameters.
     *
     * @param url The URL to search
     * @return Place ID if found, null otherwise
     */
    private String extractDirectPlaceId(String url) {
        Pattern placeIdPattern = Pattern.compile("[?&]place_id=([^&]+)");
        Matcher matcher = placeIdPattern.matcher(url);
        if (matcher.find()) {
            try {
                String placeId = URLDecoder.decode(matcher.group(1), "UTF-8");
                logger.debug("📍 Found direct place_id: {}", placeId);
                return placeId;
            } catch (Exception e) {
                logger.debug("📍 Found direct place_id (no decode): {}", matcher.group(1));
                return matcher.group(1);
            }
        }
        return null;
    }

    /**
     * Extracts place information from the data parameter in Google Maps URLs.
     * Handles various encoded formats including ChIJ, hex, and /g/ formats.
     *
     * @param url The URL containing the data parameter
     * @return Place ID, coordinates string, or null if not found
     */
    private String extractFromDataParameter(String url) {
        logger.debug("🔍 Checking for place_id in data parameter...");
        Pattern dataPattern = Pattern.compile("data=([^&\\s]+)");
        Matcher dataMatcher = dataPattern.matcher(url);

        if (dataMatcher.find()) {
            String dataParam = dataMatcher.group(1);
            logger.debug("📊 Found data parameter: {}", dataParam);

            try {
                String decodedData = URLDecoder.decode(dataParam, "UTF-8");
                logger.debug("📊 Decoded data: {}", decodedData);

                // First, try to find standard ChIJ format place IDs (these work reliably)
                Pattern chijPattern = Pattern.compile("!1s(ChIJ[^!&?]+)");
                Matcher chijMatcher = chijPattern.matcher(decodedData);
                if (chijMatcher.find()) {
                    String placeId = chijMatcher.group(1);
                    placeId = placeId.split("\\?")[0].split("&")[0].trim();
                    logger.info("✅ Found ChIJ place_id: {} - This format should work with Places API", placeId);
                    return placeId;
                }

                // Check for /g/ format - these don't work with Places API, so we'll use coordinates instead
                Pattern gFormatPattern = Pattern.compile("!16s%2Fg%2F([^!&?]+)|!16s/g/([^!&?]+)");
                Matcher gMatcher = gFormatPattern.matcher(decodedData);
                if (gMatcher.find()) {
                    String gPlaceId = gMatcher.group(1) != null ? gMatcher.group(1) : gMatcher.group(2);
                    gPlaceId = gPlaceId.split("\\?")[0].split("&")[0].trim();
                    logger.warn("⚠️ Found /g/ format place_id: {} - This format doesn't work with Places API", gPlaceId);

                    // Extract coordinates from the same data for API usage
                    Pattern coordInDataPattern = Pattern.compile("!3d(-?\\d+\\.\\d+)!4d(-?\\d+\\.\\d+)");
                    Matcher coordMatcher = coordInDataPattern.matcher(decodedData);
                    if (coordMatcher.find()) {
                        double lat = Double.parseDouble(coordMatcher.group(1));
                        double lng = Double.parseDouble(coordMatcher.group(2));
                        logger.info("🔄 Using coordinates instead of /g/ format: {}, {}", lat, lng);
                        return "COORDINATES:" + lat + "," + lng;
                    }
                }

                // Handle hex format by extracting coordinates
                Pattern hexPattern = Pattern.compile("!1s(0x[0-9a-f]+:0x[0-9a-f]+)");
                Matcher hexMatcher = hexPattern.matcher(decodedData);
                if (hexMatcher.find()) {
                    String hexPlaceId = hexMatcher.group(1);
                    logger.info("🔍 Found hex format ID: {}, extracting coordinates instead", hexPlaceId);

                    // Extract coordinates from the same data
                    Pattern coordInDataPattern = Pattern.compile("!3d(-?\\d+\\.\\d+)!4d(-?\\d+\\.\\d+)");
                    Matcher coordMatcher = coordInDataPattern.matcher(decodedData);
                    if (coordMatcher.find()) {
                        double lat = Double.parseDouble(coordMatcher.group(1));
                        double lng = Double.parseDouble(coordMatcher.group(2));
                        logger.info("🔍 Using coordinates from data: {}, {}", lat, lng);
                        return "COORDINATES:" + lat + "," + lng;
                    }
                }

            } catch (Exception e) {
                logger.debug("⚠️ Error decoding data parameter: {}", e.getMessage());
            }
        }

        logger.debug("❌ No place_id found in data parameter");
        return null;
    }

    /**
     * Extracts coordinates from URL formats that contain @lat,lng patterns.
     *
     * @param url The URL to parse
     * @return Coordinates string in format "COORDINATES:lat,lng" or null
     */
    private String extractFromCoordinatesFormat(String url) {
        Pattern coordPattern = Pattern.compile("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+),\\d+");
        Matcher coordMatcher = coordPattern.matcher(url);

        if (coordMatcher.find()) {
            try {
                double lat = Double.parseDouble(coordMatcher.group(1));
                double lng = Double.parseDouble(coordMatcher.group(2));
                logger.debug("📍 Found coordinates: {}, {}", lat, lng);
                return "COORDINATES:" + lat + "," + lng;
            } catch (NumberFormatException e) {
                logger.debug("⚠️ Invalid coordinate format");
            }
        }
        return null;
    }

    /**
     * Follows HTTP redirects for shortened URLs to get the final destination.
     *
     * @param shortUrl The shortened URL to expand
     * @return The final expanded URL or null if expansion fails
     */
    private String followRedirects(String shortUrl) {
        logger.info("🔄 Following redirects for: {}", shortUrl);

        try {
            URL url = new URL(shortUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("HEAD");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            int responseCode = connection.getResponseCode();
            logger.info("📡 Response code: {}", responseCode);

            if (responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
                    responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
                    responseCode == HttpURLConnection.HTTP_SEE_OTHER ||
                    responseCode == 307 || responseCode == 308) {

                String redirectUrl = connection.getHeaderField("Location");
                logger.info("🔄 Redirect URL: {}", redirectUrl);

                if (redirectUrl != null && !redirectUrl.isEmpty()) {
                    connection.disconnect();

                    // Handle relative redirects
                    if (redirectUrl.startsWith("/")) {
                        String baseUrl = url.getProtocol() + "://" + url.getHost();
                        redirectUrl = baseUrl + redirectUrl;
                        logger.info("🔄 Converted relative URL to: {}", redirectUrl);
                    }

                    // Follow one more redirect if needed
                    if (redirectUrl.contains("maps.app.goo.gl") || redirectUrl.contains("goo.gl") || redirectUrl.contains("g.co")) {
                        logger.info("🔄 Following another shortened URL: {}", redirectUrl);
                        return followRedirects(redirectUrl);
                    }

                    logger.info("✅ Final expanded URL: {}", redirectUrl);
                    return redirectUrl;
                } else {
                    logger.warn("⚠️ No Location header found in redirect response");
                }
            } else if (responseCode == HttpURLConnection.HTTP_OK) {
                logger.info("📄 URL returned 200, trying to extract from response body...");
                connection.disconnect();
                return extractFromResponseBody(shortUrl);
            } else {
                logger.warn("⚠️ Unexpected response code: {}", responseCode);
            }

            connection.disconnect();
        } catch (Exception e) {
            logger.error("💥 Error following redirects: {}", e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Extracts URLs from the HTML response body of a page.
     *
     * @param shortUrl The URL to fetch and parse
     * @return Extracted Google Maps URL or null
     */
    private String extractFromResponseBody(String shortUrl) {
        try {
            logger.info("📄 Extracting from response body for: {}", shortUrl);

            URL url = new URL(shortUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                int lineCount = 0;

                // Read only first 50 lines to avoid memory issues
                while ((line = reader.readLine()) != null && lineCount < 50) {
                    response.append(line).append("\n");
                    lineCount++;
                }
                reader.close();
                connection.disconnect();

                String responseBody = response.toString();

                // Look for Google Maps URLs in the response
                Pattern urlPattern = Pattern.compile("https://www\\.google\\.com/maps[^\"'\\s]+");
                Matcher matcher = urlPattern.matcher(responseBody);

                if (matcher.find()) {
                    String extractedUrl = matcher.group();
                    logger.info("✅ Found URL in response body: {}", extractedUrl);
                    return extractedUrl;
                }

                // Try alternative patterns
                Pattern altPattern = Pattern.compile("url=([^&\\s\"']+maps[^&\\s\"']+)");
                Matcher altMatcher = altPattern.matcher(responseBody);
                if (altMatcher.find()) {
                    String extractedUrl = URLDecoder.decode(altMatcher.group(1), "UTF-8");
                    logger.info("✅ Found alternative URL pattern: {}", extractedUrl);
                    return extractedUrl;
                }
            }

            connection.disconnect();
        } catch (Exception e) {
            logger.error("💥 Error extracting from response body: {}", e.getMessage());
        }

        return null;
    }

    /**
     * Extracts place ID from URLs containing place names in the path.
     *
     * @param url The URL to parse
     * @return Place ID found by searching for the place name, or null
     */
    private String extractFromPlaceUrl(String url) {
        try {
            Pattern placePattern = Pattern.compile("/place/([^/@]+)");
            Matcher matcher = placePattern.matcher(url);

            if (matcher.find()) {
                String placeName = URLDecoder.decode(matcher.group(1), "UTF-8");
                placeName = placeName.replace("+", " ");
                logger.debug("🏪 Extracted place name: {}", placeName);
                return searchPlaceByName(placeName);
            }
        } catch (Exception e) {
            logger.warn("⚠️ Error extracting from place URL: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Searches for a place by name using Google Places Text Search API.
     *
     * @param placeName The name of the place to search for
     * @return Place ID if found, null otherwise
     */
    private String searchPlaceByName(String placeName) {
        try {
            String apiKey = ApiConfig.GOOGLE_API_KEY;
            if (apiKey == null || apiKey.trim().isEmpty()) {
                logger.error("❌ Google API key not configured");
                return null;
            }

            String searchUrl = "https://maps.googleapis.com/maps/api/place/textsearch/json?" +
                    "query=" + java.net.URLEncoder.encode(placeName, "UTF-8") +
                    "&key=" + apiKey;

            String response = makeHttpRequest(searchUrl);

            if (response != null) {
                if (response.contains("\"status\" : \"OK\"") || response.contains("\"status\":\"OK\"")) {
                    Pattern placeIdPattern = Pattern.compile("\"place_id\"\\s*:\\s*\"([^\"]+)\"");
                    Matcher matcher = placeIdPattern.matcher(response);
                    if (matcher.find()) {
                        String placeId = matcher.group(1);
                        logger.debug("✅ Found place_id from text search: {}", placeId);
                        return placeId;
                    }
                } else {
                    logger.error("❌ API returned error status. Response: {}", response.substring(0, Math.min(200, response.length())));
                }
            }
        } catch (Exception e) {
            logger.warn("⚠️ Error searching place by name: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Makes an HTTP GET request to the specified URL.
     *
     * @param urlString The URL to request
     * @return Response body as string, or null if request fails
     */
    private String makeHttpRequest(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();
                connection.disconnect();
                return response.toString();
            } else {
                String errorResponse = "";
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getErrorStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorResponse += line;
                    }
                } catch (Exception e) {
                    // Ignore error reading error stream
                }
                logger.error("❌ HTTP request failed with code: {} - {}", responseCode, errorResponse);
                connection.disconnect();
                return null;
            }
        } catch (Exception e) {
            logger.error("💥 HTTP request error: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Validates whether a place ID is in a valid format for Google Places API.
     *
     * @param placeId The place ID to validate
     * @return true if the place ID appears valid, false otherwise
     */
    public boolean isValidPlaceId(String placeId) {
        if (placeId == null || placeId.trim().isEmpty()) {
            return false;
        }

        placeId = placeId.trim();

        // Accept coordinates format
        if (placeId.startsWith("COORDINATES:")) {
            return true;
        }

        // Standard ChIJ format validation
        if (placeId.startsWith("ChIJ") && placeId.length() >= 15) {
            return true;
        }

        // Reject hex format
        if (placeId.startsWith("0x")) {
            return false;
        }

        if (placeId.length() < 10) {
            return false;
        }

        // General validation for other formats
        return placeId.matches("^[A-Za-z0-9_\\-+/=]+$");
    }
}
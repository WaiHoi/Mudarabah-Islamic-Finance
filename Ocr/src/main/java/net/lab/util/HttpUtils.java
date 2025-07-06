package net.lab.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

public class HttpUtils {
    /**
     * Reads the entire content from an InputStream into a String.
     *
     * @param inputStream The InputStream to read from (e.g., connection.getInputStream() or connection.getErrorStream()).
     * @return The content of the InputStream as a String.
     * @throws IOException If an I/O error occurs.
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
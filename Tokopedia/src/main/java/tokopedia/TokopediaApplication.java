package tokopedia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Main Spring Boot application class for the Tokopedia API integration service.
 *
 * <p>This application provides REST endpoints for searching products on Tokopedia,
 * extracting product information, and performing weight-based calculations.
 * It integrates with Tokopedia's GraphQL API to retrieve product data and provides
 * both filtered and full product information responses.</p>
 *
 * <p>The application includes:</p>
 * <ul>
 *   <li>Product search functionality with rate limiting</li>
 *   <li>Weight extraction from product names</li>
 *   <li>Price per gram calculations</li>
 *   <li>Batch processing of multiple ingredients</li>
 *   <li>Health check endpoints</li>
 * </ul>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@SpringBootApplication
@EnableConfigurationProperties(TokopediaApiProperties.class)
public class TokopediaApplication {

    /**
     * Main method to start the Spring Boot application.
     *
     * <p>Initializes the Spring application context and starts the embedded
     * web server to handle incoming HTTP requests.</p>
     *
     * @param args command line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(TokopediaApplication.class, args);
    }

    /**
     * Creates and configures an ObjectMapper bean for JSON serialization/deserialization.
     *
     * <p>This ObjectMapper is used throughout the application for converting between
     * Java objects and JSON, particularly for handling Tokopedia API responses and
     * request/response bodies in the REST controllers.</p>
     *
     * @return a configured ObjectMapper instance
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
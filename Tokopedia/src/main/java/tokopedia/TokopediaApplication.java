package tokopedia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import com.fasterxml.jackson.databind.ObjectMapper;

// Main Spring Boot application class for Tokopedia API integration service
@SpringBootApplication
@EnableConfigurationProperties(TokopediaApiProperties.class)
public class TokopediaApplication {

    // Main method to start the Spring Boot application
    public static void main(String[] args) {
        SpringApplication.run(TokopediaApplication.class, args);
    }

    // Creates and configures an ObjectMapper bean for JSON serialization/deserialization
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
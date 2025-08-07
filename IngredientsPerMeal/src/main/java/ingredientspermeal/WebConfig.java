/**
 * WebConfig.java
 */
package ingredientspermeal;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

/**
 * Web configuration for HTTP clients and reactive web support.
 *
 * <p>This configuration class provides beans and settings for HTTP client
 * operations, particularly for making external API calls. It configures
 * timeouts, buffer sizes, and default headers for optimal performance.</p>
 *
 * @author Generated
 * @version 1.0
 * @since 1.0
 */
@Configuration
public class WebConfig {

    /**
     * Configures WebClient builder for external API calls.
     *
     * <p>This method creates a WebClient.Builder with the following configurations:
     * - Response timeout: 30 seconds
     * - Connection timeout: 10 seconds
     * - Maximum in-memory buffer: 1MB
     * - Default headers for API compatibility</p>
     *
     * <p>The WebClient is optimized for making HTTP calls to external services
     * like the Gemini AI API with proper timeout and buffer management.</p>
     *
     * @return configured WebClient.Builder instance for dependency injection
     */
    @Bean
    public WebClient.Builder webClientBuilder() {
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(30))
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000);

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(1024 * 1024)) // 1MB buffer
                .defaultHeader("User-Agent", "IngredientsPerMeal/1.0")
                .defaultHeader("Accept", "application/json")
                .defaultHeader("Content-Type", "application/json");
    }
}
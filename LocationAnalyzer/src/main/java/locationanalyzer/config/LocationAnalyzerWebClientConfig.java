package locationanalyzer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Duration;

/**
 * WebClient configuration for Google Maps API integration.
 * Provides optimized HTTP client with timeouts and compression.
 */
@Configuration
public class LocationAnalyzerWebClientConfig {

    /**
     * Creates configured WebClient for Google Maps API calls.
     *
     * @param webClientBuilder Spring's WebClient builder
     * @param properties application configuration properties
     * @return configured WebClient instance
     */
    @Bean("googleMapsWebClient")
    public WebClient googleMapsWebClient(WebClient.Builder webClientBuilder,
                                         LocationAnalyzerProperties properties) {

        return webClientBuilder
                .baseUrl(properties.getGoogleMapsBaseUrl())
                .defaultHeader("User-Agent", "LocationAnalyzer/1.0.0")
                .defaultHeader("Accept", "application/json")
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(properties.getWebClientMaxInMemorySize()))

                // Simple timeout configuration
                .clientConnector(new org.springframework.http.client.reactive.ReactorClientHttpConnector(
                        reactor.netty.http.client.HttpClient.create()
                                .responseTimeout(Duration.ofSeconds(properties.getGoogleMapsTimeoutSeconds()))
                                .compress(true)
                ))

                // Optional logging filter (only if enabled)
                .filter(org.springframework.web.reactive.function.client.ExchangeFilterFunction
                        .ofRequestProcessor(request -> {
                            if (properties.isGoogleMapsEnableRequestLogging()) {
                                System.out.println("Google Maps Request: " + request.method() + " " + request.url());
                            }
                            return reactor.core.publisher.Mono.just(request);
                        }))

                .build();
    }
}
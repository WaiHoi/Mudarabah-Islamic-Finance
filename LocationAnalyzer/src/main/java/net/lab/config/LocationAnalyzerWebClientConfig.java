package net.lab.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration
public class LocationAnalyzerWebClientConfig {  // Changed class name to avoid conflicts

    @Bean("googleMapsWebClient")  // Specific name to avoid conflicts
    public WebClient googleMapsWebClient(WebClient.Builder webClientBuilder, LocationAnalyzerProperties properties) {

        // Conservative connection pool for Google Maps API
        ConnectionProvider connectionProvider = ConnectionProvider.builder("google-maps-pool")
                .maxConnections(5)               // Conservative - 5 connections for Maps API
                .maxIdleTime(Duration.ofSeconds(30))
                .maxLifeTime(Duration.ofMinutes(5))  // Longer lived connections for Maps API
                .pendingAcquireMaxCount(10)
                .pendingAcquireTimeout(Duration.ofSeconds(5))
                .build();

        // HTTP client optimized for Google Maps API
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, properties.getGoogleMaps().getTimeoutSeconds() * 1000)
                .responseTimeout(Duration.ofSeconds(properties.getGoogleMaps().getTimeoutSeconds()))
                .followRedirect(true)
                .compress(true)
                .keepAlive(true)      // Keep-alive is fine for Google Maps API
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(properties.getGoogleMaps().getTimeoutSeconds(), TimeUnit.SECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(properties.getGoogleMaps().getTimeoutSeconds() - 5, TimeUnit.SECONDS)));

        return webClientBuilder
                .baseUrl(properties.getGoogleMaps().getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))

                // Headers optimized for Google Maps API
                .defaultHeader("User-Agent", "LocationAnalyzer/1.0.0 (Java/17)")
                .defaultHeader("Accept", "application/json")
                .defaultHeader("Accept-Language", "en-US,en;q=0.9")
                .defaultHeader("Accept-Encoding", "gzip, deflate")
                .defaultHeader("Cache-Control", "no-cache")

                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(2 * 1024 * 1024)) // 2MB buffer for Maps API responses

                // Enhanced error handling and request/response logging
                .filter(logRequest())
                .filter(logResponse())
                .filter(handleErrors())

                .build();
    }

    // Removed duplicate WebClient.Builder bean - use the existing one from WebConfig

    // Log outgoing requests for debugging
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(clientRequest -> {
            System.out.println("🗺️ GOOGLE MAPS REQUEST: " + clientRequest.method() + " " + clientRequest.url());
            // Don't log full headers to avoid exposing API keys
            System.out.println("📤 GOOGLE MAPS Request initiated");
            return reactor.core.publisher.Mono.just(clientRequest);
        });
    }

    // Log incoming responses for debugging
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            System.out.println("📥 GOOGLE MAPS RESPONSE: " + clientResponse.statusCode());
            if (clientResponse.statusCode().is2xxSuccessful()) {
                System.out.println("✅ GOOGLE MAPS Request successful");
            }
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }

    // Enhanced error handling
    private ExchangeFilterFunction handleErrors() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            if (clientResponse.statusCode().isError()) {
                System.err.println("❌ GOOGLE MAPS HTTP ERROR: " + clientResponse.statusCode());

                // Log specific error details for debugging
                return clientResponse.bodyToMono(String.class)
                        .doOnNext(body -> {
                            System.err.println("❌ GOOGLE MAPS Error Body: " + body);

                            // Check for specific Google Maps API error patterns
                            if (body.contains("INVALID_REQUEST")) {
                                System.err.println("💡 GOOGLE MAPS HINT: Invalid request parameters - check lat/lng and other params");
                            } else if (body.contains("OVER_QUERY_LIMIT")) {
                                System.err.println("💡 GOOGLE MAPS HINT: API quota exceeded - check billing or reduce requests");
                            } else if (body.contains("REQUEST_DENIED")) {
                                System.err.println("💡 GOOGLE MAPS HINT: API key invalid or missing - check authentication");
                            } else if (body.contains("ZERO_RESULTS")) {
                                System.err.println("💡 GOOGLE MAPS HINT: No results found for the query");
                            } else if (body.contains("UNKNOWN_ERROR")) {
                                System.err.println("💡 GOOGLE MAPS HINT: Server error - retry the request");
                            }
                        })
                        .then(reactor.core.publisher.Mono.just(clientResponse));
            }
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }
}
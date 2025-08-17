package tokopedia;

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

// Configuration class for WebClient setup optimized for Tokopedia API integration
@Configuration
public class WebClientConfig {

    // Creates and configures a WebClient bean optimized for Tokopedia API communication
    @Bean
    public WebClient webClient(TokopediaApiProperties properties) {

        // Conservative connection pool for Tokopedia API
        ConnectionProvider connectionProvider = ConnectionProvider.builder("tokopedia-pool")
                .maxConnections(3)               // Very conservative - only 3 connections
                .maxIdleTime(Duration.ofSeconds(15))
                .maxLifeTime(Duration.ofMinutes(1))  // Short lived connections
                .pendingAcquireMaxCount(5)
                .pendingAcquireTimeout(Duration.ofSeconds(3))
                .build();

        // HTTP client optimized for Tokopedia's requirements
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 12000) // 12 second connect
                .responseTimeout(Duration.ofSeconds(20))             // 20 second response
                .followRedirect(true)
                .compress(true)
                .keepAlive(false)      // IMPORTANT: Disable keep-alive to avoid connection issues
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(20, TimeUnit.SECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(15, TimeUnit.SECONDS)));

        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))

                // Use headers that match real browser requests to Tokopedia
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .defaultHeader("Accept", "*/*")
                .defaultHeader("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                .defaultHeader("Accept-Encoding", "gzip, deflate, br")
                .defaultHeader("Cache-Control", "no-cache")
                .defaultHeader("Pragma", "no-cache")

                // Required headers for Tokopedia's CORS policy
                .defaultHeader("Sec-Ch-Ua", "\"Not_A Brand\";v=\"8\", \"Chromium\";v=\"120\", \"Google Chrome\";v=\"120\"")
                .defaultHeader("Sec-Ch-Ua-Mobile", "?0")
                .defaultHeader("Sec-Ch-Ua-Platform", "\"Windows\"")
                .defaultHeader("Sec-Fetch-Dest", "empty")
                .defaultHeader("Sec-Fetch-Mode", "cors")
                .defaultHeader("Sec-Fetch-Site", "same-site")

                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(3 * 1024 * 1024)) // 3MB buffer for large responses

                // Enhanced error handling and request/response logging
                .filter(logRequest())
                .filter(logResponse())
                .filter(handleErrors())

                .build();
    }

    // Creates an exchange filter function for logging outgoing HTTP requests
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(clientRequest -> {
            System.out.println("🌐 REQUEST: " + clientRequest.method() + " " + clientRequest.url());
            System.out.println("📤 Headers: " + clientRequest.headers());
            return reactor.core.publisher.Mono.just(clientRequest);
        });
    }

    // Creates an exchange filter function for logging incoming HTTP responses
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            System.out.println("📥 RESPONSE: " + clientResponse.statusCode());
            System.out.println("📥 Headers: " + clientResponse.headers().asHttpHeaders());
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }

    // Creates an enhanced error handling filter function
    private ExchangeFilterFunction handleErrors() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            if (clientResponse.statusCode().isError()) {
                System.err.println("❌ HTTP ERROR: " + clientResponse.statusCode());

                // Log specific error details for debugging
                return clientResponse.bodyToMono(String.class)
                        .doOnNext(body -> {
                            System.err.println("❌ Error Body: " + body);

                            // Check for specific Tokopedia error patterns
                            if (body.contains("Invalid request schema")) {
                                System.err.println("💡 HINT: GraphQL schema validation failed - check query structure");
                            } else if (body.contains("CORS")) {
                                System.err.println("💡 HINT: CORS issue - check headers and origin");
                            } else if (body.contains("rate limit") || body.contains("too many")) {
                                System.err.println("💡 HINT: Rate limited - slow down requests");
                            }
                        })
                        .then(reactor.core.publisher.Mono.just(clientResponse));
            }
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }
}
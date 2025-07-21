package net.lab;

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
public class WebClientConfig {

    @Bean("tokopediaWebClient")
    public WebClient tokopediaWebClient(TokopediaApiProperties properties) {

        ConnectionProvider connectionProvider = ConnectionProvider.builder("tokopedia-pool")
                .maxConnections(3)
                .maxIdleTime(Duration.ofSeconds(15))
                .maxLifeTime(Duration.ofMinutes(1))
                .pendingAcquireMaxCount(5)
                .pendingAcquireTimeout(Duration.ofSeconds(3))
                .build();

        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 15000)
                .responseTimeout(Duration.ofSeconds(25))
                .followRedirect(true)
                .compress(true)
                .keepAlive(false)
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(25, TimeUnit.SECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(20, TimeUnit.SECONDS)));

        return WebClient.builder()
                .baseUrl("https://gql.tokopedia.com") // EXACT URL from cURL
                .clientConnector(new ReactorClientHttpConnector(httpClient))

                // DEFAULT HEADERS (will be overridden by request-specific headers)
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36")
                .defaultHeader("Accept", "*/*")
                .defaultHeader("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                .defaultHeader("Accept-Encoding", "gzip, deflate, br")

                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(5 * 1024 * 1024)) // Increase buffer size

                .filter(logRequest())
                .filter(logResponse())
                .filter(handleErrors())
                .build();
    }

    // Log outgoing requests for debugging
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(clientRequest -> {
            System.out.println("🌐 TOKOPEDIA REQUEST: " + clientRequest.method() + " " + clientRequest.url());
            System.out.println("📤 TOKOPEDIA Headers: " + clientRequest.headers());
            return reactor.core.publisher.Mono.just(clientRequest);
        });
    }

    // Log incoming responses for debugging
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            System.out.println("📥 TOKOPEDIA RESPONSE: " + clientResponse.statusCode());
            System.out.println("📥 TOKOPEDIA Headers: " + clientResponse.headers().asHttpHeaders());
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }

    // Enhanced error handling
    private ExchangeFilterFunction handleErrors() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            if (clientResponse.statusCode().isError()) {
                System.err.println("❌ TOKOPEDIA HTTP ERROR: " + clientResponse.statusCode());

                // Log specific error details for debugging
                return clientResponse.bodyToMono(String.class)
                        .doOnNext(body -> {
                            System.err.println("❌ TOKOPEDIA Error Body: " + body);

                            // Check for specific Tokopedia error patterns
                            if (body.contains("Invalid request schema")) {
                                System.err.println("💡 TOKOPEDIA HINT: GraphQL schema validation failed - check query structure");
                            } else if (body.contains("CORS")) {
                                System.err.println("💡 TOKOPEDIA HINT: CORS issue - check headers and origin");
                            } else if (body.contains("rate limit") || body.contains("too many")) {
                                System.err.println("💡 TOKOPEDIA HINT: Rate limited - slow down requests");
                            }
                        })
                        .then(reactor.core.publisher.Mono.just(clientResponse));
            }
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }
}
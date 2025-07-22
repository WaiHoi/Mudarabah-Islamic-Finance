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

        // Simple connection pool
        ConnectionProvider connectionProvider = ConnectionProvider.builder("tokopedia-pool")
                .maxConnections(2)
                .maxIdleTime(Duration.ofSeconds(20))
                .maxLifeTime(Duration.ofMinutes(2))
                .pendingAcquireMaxCount(3)
                .pendingAcquireTimeout(Duration.ofSeconds(5))
                .build();

        // Simple HTTP client configuration
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 15000) // 15 second connect
                .responseTimeout(Duration.ofSeconds(30))             // 30 second response
                .followRedirect(true)
                .compress(true)
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(30, TimeUnit.SECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(20, TimeUnit.SECONDS)));

        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))

                // MINIMAL DEFAULT HEADERS - only what's absolutely necessary
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36")

                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(5 * 1024 * 1024)) // 5MB buffer

                // Simple logging
                .filter(logRequest())
                .filter(logResponse())

                .build();
    }

    // Simple request logging
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(clientRequest -> {
            System.out.println("🌐 MINIMAL REQUEST: " + clientRequest.method() + " " + clientRequest.url());
            System.out.println("📤 Headers: " + clientRequest.headers());
            return reactor.core.publisher.Mono.just(clientRequest);
        });
    }

    // Simple response logging
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(clientResponse -> {
            System.out.println("📥 RESPONSE: " + clientResponse.statusCode());
            if (clientResponse.statusCode().isError()) {
                System.err.println("❌ ERROR STATUS: " + clientResponse.statusCode());
            } else {
                System.out.println("✅ SUCCESS STATUS: " + clientResponse.statusCode());
            }
            return reactor.core.publisher.Mono.just(clientResponse);
        });
    }
}